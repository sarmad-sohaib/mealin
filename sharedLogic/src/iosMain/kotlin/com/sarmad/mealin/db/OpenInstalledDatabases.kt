package com.sarmad.mealin.db

// User database: docs/decisions/2026-11-27-sqldelight-for-both-databases.md
// Catalog copy: docs/decisions/2026-11-27-expect-actual-catalog-copy.md

import com.sarmad.mealin.catalog.CatalogSqlDriver
import com.sarmad.mealin.catalog.openReadOnlyCatalog
import com.sarmad.mealin.catalog.openWritableSqlite
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun openInstalledDatabases(): InstalledDatabases {
    val directory = documentsDirectory()
    val installed = openReadOnlyCatalog(directory)
    val userDriver = writableDriver("$directory/user.db")
    val waterDriver = writableDriver("$directory/water.db")
    userDriver.ensureSchema(UserDatabase.Schema)
    waterDriver.ensureSchema(WaterDatabase.Schema)
    return InstalledDatabases(
        catalog = CatalogDatabase(installed.driver),
        user = UserDatabase(userDriver),
        water = WaterDatabase(waterDriver),
        catalogDriver = installed.driver,
        userDriver = userDriver,
    )
}

private fun writableDriver(path: String): CatalogSqlDriver {
    return CatalogSqlDriver(openWritableSqlite(path))
}

@OptIn(ExperimentalForeignApi::class)
private fun documentsDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return url?.path ?: error("Could not open the documents directory")
}
