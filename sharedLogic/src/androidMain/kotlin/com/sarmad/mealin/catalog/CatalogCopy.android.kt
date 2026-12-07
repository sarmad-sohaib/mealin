package com.sarmad.mealin.catalog

// Catalog copy: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md
// expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File

private const val databaseFileName = "catalog.db"
private const val checksumFileName = "catalog.db.sha256"
private const val writingFileName = "catalog.db.writing"

internal var hostCatalogOpener: ((String) -> CatalogConnection)? = null

internal fun openWritableSqlite(path: String): CatalogConnection {
    return AndroidSdkCatalogConnection.openWritable(path)
}

actual fun openReadOnlyCatalog(storageDirectory: String): InstalledCatalog {
    val root = File(storageDirectory)
    check(root.isDirectory || root.mkdirs()) { "Could not create $storageDirectory" }
    val bundledBytes = readBundled(databaseFileName)
    val bundledChecksum = readBundled(checksumFileName).decodeToString()
    val destination = File(root, databaseFileName)
    val existing = if (destination.isFile) destination.readBytes() else null
    val copied = installCatalog(
        bundledBytes = bundledBytes,
        bundledChecksum = bundledChecksum,
        existingBytes = existing,
        write = { bytes ->
            replaceFile(
                root = root,
                destination = destination,
                bytes = bytes,
            )
        },
    )
    val opener = hostCatalogOpener
    val connection = if (opener != null) {
        opener(destination.absolutePath)
    } else {
        AndroidSdkCatalogConnection.open(destination.absolutePath)
    }
    return InstalledCatalog(
        driver = CatalogSqlDriver(connection),
        checksum = normalizeCatalogChecksum(bundledChecksum),
        copied = copied,
        path = destination.absolutePath,
    )
}

private fun readBundled(name: String): ByteArray {
    val override = when (name) {
        databaseFileName -> System.getProperty("mealin.bundled.catalog")
        checksumFileName -> System.getProperty("mealin.bundled.checksum")
        else -> null
    }
    if (!override.isNullOrEmpty()) {
        return File(override).readBytes()
    }
    return readAsset(name)
}

private fun readAsset(name: String): ByteArray {
    val thread = Class.forName("android.app.ActivityThread")
    val application = thread.getMethod("currentApplication").invoke(null)
        ?: error("Catalog copy needs an Application")
    val assets = application.javaClass.getMethod("getAssets").invoke(application)
        as android.content.res.AssetManager
    return assets.open(name).use { input -> input.readBytes() }
}

private fun replaceFile(root: File, destination: File, bytes: ByteArray) {
    val temporary = File(root, writingFileName)
    temporary.writeBytes(bytes)
    if (destination.exists() && !destination.delete()) {
        error("Could not replace ${destination.path}")
    }
    if (!temporary.renameTo(destination)) {
        error("Could not move ${temporary.path}")
    }
}

private class AndroidSdkCatalogConnection private constructor(
    private val database: SQLiteDatabase,
) : CatalogConnection {
    override fun prepare(sql: String): CatalogStatement {
        return AndroidSdkCatalogStatement(database, sql)
    }

    override fun close() {
        database.close()
    }

    companion object {
        fun open(path: String): AndroidSdkCatalogConnection {
            val database = SQLiteDatabase.openDatabase(
                path,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            return AndroidSdkCatalogConnection(database)
        }

        fun openWritable(path: String): AndroidSdkCatalogConnection {
            val parent = File(path).parentFile
            if (parent != null && !parent.isDirectory) {
                check(parent.mkdirs()) { "Could not create ${parent.path}" }
            }
            val database = SQLiteDatabase.openOrCreateDatabase(path, null)
            database.execSQL("PRAGMA foreign_keys = ON")
            return AndroidSdkCatalogConnection(database)
        }
    }
}

private class AndroidSdkCatalogStatement(
    private val database: SQLiteDatabase,
    private val sql: String,
) : CatalogStatement {
    private val values = mutableMapOf<Int, Any?>()
    private var cursor: Cursor? = null
    private var executed = false

    override fun bindNull(index: Int) {
        values[index] = null
    }

    override fun bindLong(index: Int, value: Long) {
        values[index] = value
    }

    override fun bindDouble(index: Int, value: Double) {
        values[index] = value
    }

    override fun bindText(index: Int, value: String) {
        values[index] = value
    }

    override fun bindBlob(index: Int, value: ByteArray) {
        values[index] = value
    }

    override fun step(): Boolean {
        val current = cursor
        if (current != null) {
            return current.moveToNext()
        }
        if (executed) {
            return false
        }
        if (isQuery(sql)) {
            val opened = database.rawQuery(sql, stringArgs())
            cursor = opened
            return opened.moveToNext()
        }
        val args = objectArgs()
        if (args == null) {
            database.execSQL(sql)
        } else {
            database.execSQL(sql, args)
        }
        executed = true
        return false
    }

    override fun isNull(index: Int): Boolean {
        return cursor().isNull(index)
    }

    override fun getLong(index: Int): Long = cursor().getLong(index)

    override fun getDouble(index: Int): Double = cursor().getDouble(index)

    override fun getText(index: Int): String = cursor().getString(index) ?: ""

    override fun getBlob(index: Int): ByteArray = cursor().getBlob(index) ?: ByteArray(0)

    override fun close() {
        cursor?.close()
        cursor = null
    }

    private fun cursor(): Cursor {
        return cursor ?: error("Query has no current row")
    }

    @Suppress("UNCHECKED_CAST")
    private fun stringArgs(): Array<String> {
        val count = values.keys.maxOrNull() ?: 0
        return Array(count) { offset ->
            when (val value = values[offset + 1]) {
                null -> null
                is String -> value
                is ByteArray -> error("Android query bindings do not accept blobs")
                else -> value.toString()
            }
        } as Array<String>
    }

    private fun objectArgs(): Array<Any>? {
        if (values.isEmpty()) {
            return null
        }
        val count = values.keys.maxOrNull() ?: 0
        return Array(count) { offset ->
            values[offset + 1] ?: error("Android write bindings do not accept null")
        }
    }
}

private fun isQuery(sql: String): Boolean {
    val start = sql.trimStart().lowercase()
    if (start.startsWith("pragma")) {
        return !start.contains("=")
    }
    return start.startsWith("select") || start.startsWith("with")
}
