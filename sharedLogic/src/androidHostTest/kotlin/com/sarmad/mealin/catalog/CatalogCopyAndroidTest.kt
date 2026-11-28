package com.sarmad.mealin.catalog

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
