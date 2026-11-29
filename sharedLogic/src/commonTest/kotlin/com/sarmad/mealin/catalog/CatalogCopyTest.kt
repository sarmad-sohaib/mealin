package com.sarmad.mealin.catalog

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

interface CatalogCopyFiles {
    fun storageDirectory(): String

    fun readChecksumFile(): String

    fun readBytes(path: String): ByteArray

    fun appendByte(path: String)

    fun modifiedAt(path: String): Long

    fun setModifiedAt(path: String, epochMillis: Long)

    fun deleteStorage(directory: String)
}

class CatalogChecksumTest {

    @Test
    fun emptyAndAbcMatchTheKnownDigests() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            sha256Hex(ByteArray(0)),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256Hex("abc".encodeToByteArray()),
        )
    }
}

fun assertInstalledCatalogMatchesTheExport(files: CatalogCopyFiles) {
    val directory = files.storageDirectory()
    try {
        val expectedChecksum = files.readChecksumFile().trim()
        val installed = openReadOnlyCatalog(directory)
        try {
            assertEquals(expectedChecksum, installed.checksum)
            assertTrue(installed.copied)
            assertExportedCatalog(installed.driver)
            assertEquals(expectedChecksum, sha256Hex(files.readBytes(installed.path)))
            assertFails {
                installed.driver.execute(
                    identifier = null,
                    sql = "CREATE TABLE catalog_copy_probe(id INTEGER)",
                    parameters = 0,
                )
            }
        } finally {
            installed.driver.close()
        }
    } finally {
        files.deleteStorage(directory)
    }
}

fun assertSecondCopyWithTheSameChecksumDoesNotWrite(files: CatalogCopyFiles) {
    val directory = files.storageDirectory()
    try {
        val expectedChecksum = files.readChecksumFile().trim()
        val first = openReadOnlyCatalog(directory)
        first.driver.close()
        files.setModifiedAt(first.path, 1_700_000_000_000L)
        val stamped = files.modifiedAt(first.path)
        val second = openReadOnlyCatalog(directory)
        try {
            assertFalse(second.copied)
            assertEquals(stamped, files.modifiedAt(second.path))
            assertEquals(expectedChecksum, second.checksum)
            assertEquals(expectedChecksum, sha256Hex(files.readBytes(second.path)))
        } finally {
            second.driver.close()
        }
    } finally {
        files.deleteStorage(directory)
    }
}

fun assertDifferentChecksumReplacesTheInstalledFile(files: CatalogCopyFiles) {
    val directory = files.storageDirectory()
    try {
        val expectedChecksum = files.readChecksumFile().trim()
        val first = openReadOnlyCatalog(directory)
        first.driver.close()
        files.appendByte(first.path)
        val replaced = openReadOnlyCatalog(directory)
        try {
            assertTrue(replaced.copied)
            assertEquals(expectedChecksum, replaced.checksum)
            assertEquals(expectedChecksum, sha256Hex(files.readBytes(replaced.path)))
            assertExportedCatalog(replaced.driver)
        } finally {
            replaced.driver.close()
        }
    } finally {
        files.deleteStorage(directory)
    }
}

private fun assertExportedCatalog(driver: SqlDriver) {
    val row = driver.executeQuery(
        identifier = null,
        sql = "SELECT name, calories FROM Food WHERE id = ?",
        mapper = { cursor ->
            check(cursor.next().value)
            val name = cursor.getString(0) ?: error("Food id 2 has no name")
            val calories = cursor.getDouble(1) ?: error("Food id 2 has no calories")
            QueryResult.Value(name to calories)
        },
        parameters = 1,
        binders = {
            bindLong(0, 2L)
        },
    ).value
    assertEquals("Banana, Medium, 7\" - 7 7/8\" Long", row.first)
    assertEquals(89.0, row.second)
    assertEquals(100_000L, count(driver, "SELECT COUNT(*) FROM Food"))
    assertEquals(198L, count(driver, "SELECT COUNT(*) FROM activities"))
    assertTrue(2L in foodIdsMatching(driver, "banana"))
}

private fun count(driver: SqlDriver, sql: String): Long {
    return driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor ->
            check(cursor.next().value)
            QueryResult.Value(cursor.getLong(0) ?: error("COUNT returned null"))
        },
        parameters = 0,
    ).value
}

private fun foodIdsMatching(driver: SqlDriver, query: String): List<Long> {
    return driver.executeQuery(
        identifier = null,
        sql = "SELECT rowid FROM FoodFTS WHERE FoodFTS MATCH ?",
        mapper = { cursor ->
            val ids = mutableListOf<Long>()
            while (cursor.next().value) {
                val id = cursor.getLong(0)
                if (id != null) {
                    ids.add(id)
                }
            }
            QueryResult.Value(ids)
        },
        parameters = 1,
        binders = {
            bindString(0, query)
        },
    ).value
}
