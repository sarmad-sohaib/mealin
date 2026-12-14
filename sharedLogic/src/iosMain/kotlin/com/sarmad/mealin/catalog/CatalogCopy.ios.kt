@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.sarmad.mealin.catalog

// Catalog copy: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md
// expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.COpaquePointerVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cstr
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSRecursiveLock
import platform.Foundation.dataWithContentsOfFile
import platform.posix.RTLD_NOW
import platform.posix.dlerror
import platform.posix.dlopen
import platform.posix.dlsym
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.memcpy

private const val databaseFileName = "catalog.db"
private const val checksumFileName = "catalog.db.sha256"
private const val writingFileName = "catalog.db.writing"
private const val sqliteOk = 0
private const val sqliteRow = 100
private const val sqliteDone = 101
private const val sqliteNull = 5
private const val sqliteOpenReadonly = 1
private const val sqliteOpenReadWrite = 2
private const val sqliteOpenCreate = 4

private val sqliteTransient = (-1L).toCPointer<CFunction<(COpaquePointer?) -> Unit>>()

actual fun openReadOnlyCatalog(storageDirectory: String): InstalledCatalog {
    val created = NSFileManager.defaultManager.createDirectoryAtPath(
        path = storageDirectory,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    check(created || NSFileManager.defaultManager.fileExistsAtPath(storageDirectory)) {
        "Could not create $storageDirectory"
    }
    val bundledBytes = readBytes(bundledDatabasePath())
    val bundledChecksum = readBytes(bundledChecksumPath()).decodeToString()
    val destination = storageDirectory.trimEnd('/') + "/" + databaseFileName
    val existing = if (NSFileManager.defaultManager.fileExistsAtPath(destination)) {
        readBytes(destination)
    } else {
        null
    }
    val copied = installCatalog(
        bundledBytes = bundledBytes,
        bundledChecksum = bundledChecksum,
        existingBytes = existing,
        write = { bytes ->
            replaceFile(
                storageDirectory = storageDirectory,
                destination = destination,
                bytes = bytes,
            )
        },
    )
    return InstalledCatalog(
        driver = CatalogSqlDriver(IosSqliteConnection.open(destination)),
        checksum = normalizeCatalogChecksum(bundledChecksum),
        copied = copied,
        path = destination,
    )
}

private fun bundledDatabasePath(): String {
    return bundledPath(
        resourceName = "catalog",
        resourceType = "db",
        fileName = databaseFileName,
    )
}

private fun bundledChecksumPath(): String {
    return bundledPath(
        resourceName = "catalog.db",
        resourceType = "sha256",
        fileName = checksumFileName,
    )
}

private fun bundledPath(
    resourceName: String,
    resourceType: String,
    fileName: String,
): String {
    NSBundle.mainBundle.pathForResource(resourceName, resourceType)?.let { return it }
    return mealinRepoFile(fileName)
}

internal fun mealinRepoFile(name: String): String {
    val starts = listOfNotNull(
        NSBundle.mainBundle.executablePath,
        NSFileManager.defaultManager.currentDirectoryPath,
    )
    for (start in starts) {
        repoFileFrom(start, name)?.let { return it }
    }
    error("Could not find catalog/$name from $starts")
}

private fun repoFileFrom(start: String, name: String): String? {
    var dir = start.trimEnd('/')
    repeat(16) {
        if (NSFileManager.defaultManager.fileExistsAtPath("$dir/settings.gradle.kts")) {
            val candidate = "$dir/catalog/$name"
            if (NSFileManager.defaultManager.fileExistsAtPath(candidate)) {
                return candidate
            }
        }
        dir = parentPath(dir) ?: return null
    }
    return null
}

private fun parentPath(path: String): String? {
    val slash = path.lastIndexOf('/')
    if (slash <= 0) {
        return null
    }
    return path.substring(0, slash)
}

private fun readBytes(path: String): ByteArray {
    val data = NSData.dataWithContentsOfFile(path) ?: error("Could not read $path")
    val size = data.length.toInt()
    if (size == 0) {
        return ByteArray(0)
    }
    val bytes = ByteArray(size)
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    return bytes
}

private fun replaceFile(storageDirectory: String, destination: String, bytes: ByteArray) {
    val temporary = storageDirectory.trimEnd('/') + "/" + writingFileName
    val file = fopen(temporary, "wb") ?: error("Could not open $temporary")
    try {
        val written = bytes.usePinned { pinned ->
            fwrite(pinned.addressOf(0), 1u, bytes.size.toULong(), file)
        }
        check(written.toLong() == bytes.size.toLong()) { "Could not write $temporary" }
    } finally {
        fclose(file)
    }
    val files = NSFileManager.defaultManager
    if (files.fileExistsAtPath(destination)) {
        check(files.removeItemAtPath(destination, error = null)) {
            "Could not replace $destination"
        }
    }
    check(files.moveItemAtPath(temporary, toPath = destination, error = null)) {
        "Could not move $temporary"
    }
}

private class IosSqliteConnection private constructor(
    private val database: COpaquePointer,
) : CatalogConnection {
    // One connection is used from Today and from a store dispatcher. SQLite crashes if those overlap.
    // The SQL bytes stay pinned for prepare. A temporary cstr can be freed while SQLite is still parsing.
    private val lock = NSRecursiveLock()

    override fun prepare(sql: String): CatalogStatement {
        lock.lock()
        try {
            val statement = memScoped {
                val out = alloc<COpaquePointerVar>()
                val bytes = sql.encodeToByteArray()
                val code = bytes.usePinned { pinned ->
                    sqliteApi.prepare(
                        database,
                        if (bytes.isEmpty()) null else pinned.addressOf(0),
                        bytes.size,
                        out.ptr,
                        null,
                    )
                }
                check(code == sqliteOk) { sqliteMessage(database, code) }
                out.value ?: error(sqliteMessage(database, code))
            }
            return IosSqliteStatement(
                database = database,
                statement = statement,
                unlock = lock::unlock,
            )
        } catch (error: Throwable) {
            lock.unlock()
            throw error
        }
    }

    override fun close() {
        val code = sqliteApi.close(database)
        check(code == sqliteOk) { "Could not close catalog ($code)" }
    }

    companion object {
        fun open(path: String): IosSqliteConnection = open(path, sqliteOpenReadonly)

        fun openWritable(path: String): IosSqliteConnection {
            return open(path, sqliteOpenReadWrite or sqliteOpenCreate)
        }

        private fun open(path: String, flags: Int): IosSqliteConnection {
            val database = memScoped {
                val out = alloc<COpaquePointerVar>()
                val code = sqliteApi.open(path.cstr.ptr, out.ptr, flags, null)
                val opened = out.value
                check(code == sqliteOk && opened != null) {
                    if (opened != null) {
                        val message = sqliteMessage(opened, code)
                        sqliteApi.close(opened)
                        message
                    } else {
                        "Could not open $path ($code)"
                    }
                }
                opened
            }
            return IosSqliteConnection(database)
        }
    }
}

internal fun openWritableSqlite(path: String): CatalogConnection {
    val connection = IosSqliteConnection.openWritable(path)
    connection.prepare("PRAGMA foreign_keys = ON").use { statement ->
        statement.step()
    }
    return connection
}

private class IosSqliteStatement(
    private val database: COpaquePointer,
    private val statement: COpaquePointer,
    private val unlock: () -> Unit,
) : CatalogStatement {
    private var closed = false
    override fun bindNull(index: Int) {
        checkCode(sqliteApi.bindNull(statement, index))
    }

    override fun bindLong(index: Int, value: Long) {
        checkCode(sqliteApi.bindInt64(statement, index, value))
    }

    override fun bindDouble(index: Int, value: Double) {
        checkCode(sqliteApi.bindDouble(statement, index, value))
    }

    override fun bindText(index: Int, value: String) {
        if (value.isEmpty()) {
            memScoped {
                checkCode(
                    sqliteApi.bindText(
                        statement,
                        index,
                        "".cstr.ptr,
                        0,
                        sqliteTransient,
                    ),
                )
            }
            return
        }
        val bytes = value.encodeToByteArray()
        bytes.usePinned { pinned ->
            checkCode(
                sqliteApi.bindText(
                    statement,
                    index,
                    pinned.addressOf(0),
                    bytes.size,
                    sqliteTransient,
                ),
            )
        }
    }

    override fun bindBlob(index: Int, value: ByteArray) {
        value.usePinned { pinned ->
            checkCode(
                sqliteApi.bindBlob(
                    statement,
                    index,
                    if (value.isEmpty()) null else pinned.addressOf(0),
                    value.size,
                    sqliteTransient,
                ),
            )
        }
    }

    override fun step(): Boolean {
        val code = sqliteApi.step(statement)
        if (code == sqliteRow) {
            return true
        }
        if (code == sqliteDone) {
            return false
        }
        error(sqliteMessage(database, code))
    }

    override fun isNull(index: Int): Boolean {
        return sqliteApi.columnType(statement, index) == sqliteNull
    }

    override fun getLong(index: Int): Long = sqliteApi.columnInt64(statement, index)

    override fun getDouble(index: Int): Double = sqliteApi.columnDouble(statement, index)

    override fun getText(index: Int): String {
        return sqliteApi.columnText(statement, index)?.toKString() ?: ""
    }

    override fun getBlob(index: Int): ByteArray {
        val size = sqliteApi.columnBytes(statement, index)
        if (size <= 0) {
            return ByteArray(0)
        }
        val pointer = sqliteApi.columnBlob(statement, index) ?: return ByteArray(0)
        return pointer.reinterpret<ByteVar>().readBytes(size)
    }

    override fun close() {
        if (closed) {
            return
        }
        closed = true
        try {
            sqliteApi.finalize(statement)
        } finally {
            unlock()
        }
    }

    private fun checkCode(code: Int) {
        check(code == sqliteOk) { sqliteMessage(database, code) }
    }
}

private class SqliteApi(
    handle: CPointer<*>,
) {
    val open = symbol<OpenFunction>(handle, "sqlite3_open_v2")
    val prepare = symbol<PrepareFunction>(handle, "sqlite3_prepare_v2")
    val bindNull = symbol<BindIndexFunction>(handle, "sqlite3_bind_null")
    val bindInt64 = symbol<BindInt64Function>(handle, "sqlite3_bind_int64")
    val bindDouble = symbol<BindDoubleFunction>(handle, "sqlite3_bind_double")
    val bindText = symbol<BindBytesFunction>(handle, "sqlite3_bind_text")
    val bindBlob = symbol<BindBytesFunction>(handle, "sqlite3_bind_blob")
    val step = symbol<StepFunction>(handle, "sqlite3_step")
    val columnType = symbol<ColumnIntFunction>(handle, "sqlite3_column_type")
    val columnInt64 = symbol<ColumnInt64Function>(handle, "sqlite3_column_int64")
    val columnDouble = symbol<ColumnDoubleFunction>(handle, "sqlite3_column_double")
    val columnText = symbol<ColumnTextFunction>(handle, "sqlite3_column_text")
    val columnBlob = symbol<ColumnBlobFunction>(handle, "sqlite3_column_blob")
    val columnBytes = symbol<ColumnIntFunction>(handle, "sqlite3_column_bytes")
    val finalize = symbol<StepFunction>(handle, "sqlite3_finalize")
    val close = symbol<StepFunction>(handle, "sqlite3_close")
    val errmsg = symbol<ErrmsgFunction>(handle, "sqlite3_errmsg")
}

private val sqliteApi: SqliteApi by lazy {
    val handle = dlopen("libsqlite3.dylib", RTLD_NOW)
        ?: dlopen("/usr/lib/libsqlite3.dylib", RTLD_NOW)
        ?: error("Could not load libsqlite3: ${dlerror()?.toKString() ?: "unknown"}")
    SqliteApi(handle)
}

private fun sqliteMessage(database: COpaquePointer, code: Int): String {
    val message = sqliteApi.errmsg(database)?.toKString() ?: "sqlite error"
    return "$message ($code)"
}

private inline fun <reified T : Function<*>> symbol(handle: CPointer<*>, name: String): CPointer<CFunction<T>> {
    val found = dlsym(handle, name) ?: error("Missing $name")
    return found.reinterpret()
}

private typealias OpenFunction = (
    CPointer<ByteVar>?,
    CPointer<COpaquePointerVar>?,
    Int,
    CPointer<ByteVar>?,
) -> Int

private typealias PrepareFunction = (
    COpaquePointer?,
    CPointer<ByteVar>?,
    Int,
    CPointer<COpaquePointerVar>?,
    CPointer<CPointerVar<ByteVar>>?,
) -> Int

private typealias BindIndexFunction = (COpaquePointer?, Int) -> Int

private typealias BindInt64Function = (COpaquePointer?, Int, Long) -> Int

private typealias BindDoubleFunction = (COpaquePointer?, Int, Double) -> Int

private typealias BindBytesFunction = (
    COpaquePointer?,
    Int,
    CPointer<ByteVar>?,
    Int,
    CPointer<CFunction<(COpaquePointer?) -> Unit>>?,
) -> Int

private typealias StepFunction = (COpaquePointer?) -> Int

private typealias ColumnIntFunction = (COpaquePointer?, Int) -> Int

private typealias ColumnInt64Function = (COpaquePointer?, Int) -> Long

private typealias ColumnDoubleFunction = (COpaquePointer?, Int) -> Double

private typealias ColumnTextFunction = (COpaquePointer?, Int) -> CPointer<ByteVar>?

private typealias ColumnBlobFunction = (COpaquePointer?, Int) -> COpaquePointer?

private typealias ErrmsgFunction = (COpaquePointer?) -> CPointer<ByteVar>?
