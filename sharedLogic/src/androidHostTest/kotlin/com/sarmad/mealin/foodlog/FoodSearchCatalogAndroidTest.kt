package com.sarmad.mealin.foodlog

// Real catalog: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md
// Timing: docs/decisions/2026-12-23-catalog-search-pages-the-match.md

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import com.sarmad.mealin.catalog.CatalogConnection
import com.sarmad.mealin.catalog.CatalogStatement
import com.sarmad.mealin.catalog.hostCatalogOpener
import com.sarmad.mealin.catalog.openReadOnlyCatalog
import java.io.File
import kotlin.test.Test

class FoodSearchCatalogAndroidTest {

    @Test
    fun bananaReturnsFoodId2() {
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
        val directory = File(
            System.getProperty("java.io.tmpdir"),
            "food-search-${System.nanoTime()}",
        )
        check(directory.mkdirs()) { "Could not create ${directory.path}" }
        val installed = openReadOnlyCatalog(directory.absolutePath)
        try {
            assertBananaSearchReturnsFoodId2(installed.driver)
        } finally {
            installed.driver.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun bananaFirstPageStaysInsideBudget() {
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
        val directory = File(
            System.getProperty("java.io.tmpdir"),
            "food-search-timing-${System.nanoTime()}",
        )
        check(directory.mkdirs()) { "Could not create ${directory.path}" }
        val installed = openReadOnlyCatalog(directory.absolutePath)
        try {
            assertBananaFirstPageStaysInsideBudget(installed.driver)
        } finally {
            installed.driver.close()
            directory.deleteRecursively()
        }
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
