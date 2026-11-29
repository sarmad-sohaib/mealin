package com.sarmad.mealin.catalog

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import java.io.File
import kotlin.test.Test

class CatalogCopyAndroidTest {

    @Test
    fun installedCatalogMatchesTheExport() {
        assertInstalledCatalogMatchesTheExport(AndroidCatalogCopyFiles())
    }

    @Test
    fun secondCopyWithTheSameChecksumDoesNotWrite() {
        assertSecondCopyWithTheSameChecksumDoesNotWrite(AndroidCatalogCopyFiles())
    }

    @Test
    fun differentChecksumReplacesTheInstalledFile() {
        assertDifferentChecksumReplacesTheInstalledFile(AndroidCatalogCopyFiles())
    }
}

private class AndroidCatalogCopyFiles : CatalogCopyFiles {
    init {
        val root = repoRoot()
        System.setProperty(
            "mealin.bundled.catalog",
            File(root, "catalog/catalog.db").absolutePath,
        )
        System.setProperty(
            "mealin.bundled.checksum",
            File(root, "catalog/catalog.db.sha256").absolutePath,
        )
        hostCatalogOpener = { path ->
            val connection = BundledSQLiteDriver().open(path, SQLITE_OPEN_READONLY)
            HostCatalogConnection(connection)
        }
    }

    override fun storageDirectory(): String {
        val directory = File(
            System.getProperty("java.io.tmpdir"),
            "catalog-copy-${System.nanoTime()}",
        )
        check(directory.mkdirs()) { "Could not create ${directory.path}" }
        return directory.absolutePath
    }

    override fun readChecksumFile(): String {
        return File(repoRoot(), "catalog/catalog.db.sha256").readText()
    }

    override fun readBytes(path: String): ByteArray {
        return File(path).readBytes()
    }

    override fun appendByte(path: String) {
        File(path).appendBytes(byteArrayOf(1))
    }

    override fun modifiedAt(path: String): Long {
        return File(path).lastModified()
    }

    override fun setModifiedAt(path: String, epochMillis: Long) {
        check(File(path).setLastModified(epochMillis)) { "Could not set mtime for $path" }
    }

    override fun deleteStorage(directory: String) {
        File(directory).deleteRecursively()
    }
}

private class HostCatalogConnection(
    private val connection: SQLiteConnection,
) : CatalogConnection {
    override fun prepare(sql: String): CatalogStatement {
        return HostCatalogStatement(connection.prepare(sql))
    }

    override fun close() {
        connection.close()
    }
}

private class HostCatalogStatement(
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

private fun repoRoot(): File {
    val userDir = System.getProperty("user.dir") ?: error("user.dir is not set")
    var dir = File(userDir).absoluteFile
    while (true) {
        if (File(dir, "settings.gradle.kts").isFile && File(dir, "catalog/catalog.db.sha256").isFile) {
            return dir
        }
        dir = dir.parentFile ?: error("Repo root not found from $userDir")
    }
}
