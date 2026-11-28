package com.sarmad.mealin.catalog

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import java.io.File

private const val databaseFileName = "catalog.db"
private const val checksumFileName = "catalog.db.sha256"
private const val writingFileName = "catalog.db.writing"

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
    val connection = BundledSQLiteDriver().open(
        destination.absolutePath,
        SQLITE_OPEN_READONLY,
    )
    return InstalledCatalog(
        driver = CatalogSqlDriver(BundledCatalogConnection(connection)),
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
