package com.sarmad.mealin.catalog

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.dataWithContentsOfFile
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.memcpy

private const val databaseFileName = "catalog.db"
private const val checksumFileName = "catalog.db.sha256"
private const val writingFileName = "catalog.db.writing"

@OptIn(ExperimentalForeignApi::class)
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
    val connection = BundledSQLiteDriver().open(destination, SQLITE_OPEN_READONLY)
    return InstalledCatalog(
        driver = CatalogSqlDriver(BundledCatalogConnection(connection)),
        checksum = normalizeCatalogChecksum(bundledChecksum),
        copied = copied,
        path = destination,
    )
}

private fun bundledDatabasePath(): String {
    return bundledPath(
        environmentKey = "MEALIN_BUNDLED_CATALOG",
        resourceName = "catalog",
        resourceType = "db",
    )
}

private fun bundledChecksumPath(): String {
    return bundledPath(
        environmentKey = "MEALIN_BUNDLED_CHECKSUM",
        resourceName = "catalog.db",
        resourceType = "sha256",
    )
}

private fun bundledPath(
    environmentKey: String,
    resourceName: String,
    resourceType: String,
): String {
    val override = NSProcessInfo.processInfo.environment[environmentKey] as? String
    if (!override.isNullOrEmpty()) {
        return override
    }
    return NSBundle.mainBundle.pathForResource(resourceName, resourceType)
        ?: error("Missing bundled $resourceName.$resourceType")
}

@OptIn(ExperimentalForeignApi::class)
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

@OptIn(ExperimentalForeignApi::class)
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

private class BundledCatalogConnection(
    private val connection: SQLiteConnection,
) : CatalogConnection {
    override fun prepare(sql: String): CatalogStatement {
        return BundledCatalogStatement(connection.prepare(sql))
    }

    override fun close() {
        connection.close()
    }
}

private class BundledCatalogStatement(
    private val statement: SQLiteStatement,
) : CatalogStatement {
    override fun bindNull(index: Int) {
        statement.bindNull(index)
    }

    override fun bindLong(index: Int, value: Long) {
        statement.bindLong(index, value)
    }

    override fun bindDouble(index: Int, value: Double) {
        statement.bindDouble(index, value)
    }

    override fun bindText(index: Int, value: String) {
        statement.bindText(index, value)
    }

    override fun bindBlob(index: Int, value: ByteArray) {
        statement.bindBlob(index, value)
    }

    override fun step(): Boolean = statement.step()

    override fun isNull(index: Int): Boolean = statement.isNull(index)

    override fun getLong(index: Int): Long = statement.getLong(index)

    override fun getDouble(index: Int): Double = statement.getDouble(index)

    override fun getText(index: Int): String = statement.getText(index)

    override fun getBlob(index: Int): ByteArray = statement.getBlob(index)

    override fun close() {
        statement.close()
    }
}
