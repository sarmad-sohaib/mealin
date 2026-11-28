package com.sarmad.mealin.catalog

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.set
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.dataWithContentsOfFile
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.memcpy
import platform.posix.stat
import platform.posix.timeval
import platform.posix.utimes
import kotlin.test.Test

class CatalogCopyIosTest {

    @Test
    fun installedCatalogMatchesTheExport() {
        assertInstalledCatalogMatchesTheExport(IosCatalogCopyFiles())
    }

    @Test
    fun secondCopyWithTheSameChecksumDoesNotWrite() {
        assertSecondCopyWithTheSameChecksumDoesNotWrite(IosCatalogCopyFiles())
    }

    @Test
    fun differentChecksumReplacesTheInstalledFile() {
        assertDifferentChecksumReplacesTheInstalledFile(IosCatalogCopyFiles())
    }
}

@OptIn(ExperimentalForeignApi::class)
private class IosCatalogCopyFiles : CatalogCopyFiles {
    override fun storageDirectory(): String {
        val directory = NSTemporaryDirectory() + "catalog-copy-" + NSUUID().UUIDString
        val created = NSFileManager.defaultManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        check(created) { "Could not create $directory" }
        return directory
    }

    override fun readChecksumFile(): String {
        val path = NSProcessInfo.processInfo.environment["MEALIN_BUNDLED_CHECKSUM"] as? String
            ?: error("MEALIN_BUNDLED_CHECKSUM is not set")
        return readBytes(path).decodeToString()
    }

    override fun readBytes(path: String): ByteArray {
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

    override fun appendByte(path: String) {
        val bytes = readBytes(path)
        val longer = ByteArray(bytes.size + 1)
        bytes.copyInto(longer)
        longer[bytes.size] = 1
        writeBytes(path, longer)
    }

    override fun modifiedAt(path: String): Long {
        return memScoped {
            val info = alloc<stat>()
            check(stat(path, info.ptr) == 0) { "Could not read attributes of $path" }
            info.st_mtimespec.tv_sec * 1000L + info.st_mtimespec.tv_nsec / 1_000_000L
        }
    }

    override fun setModifiedAt(path: String, epochMillis: Long) {
        memScoped {
            val times = allocArray<timeval>(2)
            val seconds = epochMillis / 1000
            val microseconds = ((epochMillis % 1000) * 1000).toInt()
            times[0].tv_sec = seconds
            times[0].tv_usec = microseconds
            times[1].tv_sec = seconds
            times[1].tv_usec = microseconds
            check(utimes(path, times) == 0) { "Could not set mtime for $path" }
        }
    }

    override fun deleteStorage(directory: String) {
        NSFileManager.defaultManager.removeItemAtPath(
            path = directory,
            error = null,
        )
    }

    private fun writeBytes(path: String, bytes: ByteArray) {
        val file = fopen(path, "wb") ?: error("Could not open $path")
        try {
            val written = bytes.usePinned { pinned ->
                fwrite(
                    pinned.addressOf(0),
                    1u,
                    bytes.size.toULong(),
                    file,
                )
            }
            check(written.toLong() == bytes.size.toLong()) { "Could not write $path" }
        } finally {
            fclose(file)
        }
    }
}
