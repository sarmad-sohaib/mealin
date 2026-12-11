package com.sarmad.mealin.db

// User database: docs/decisions/2026-11-27-sqldelight-for-both-databases.md
// Catalog copy: docs/decisions/2026-11-27-expect-actual-catalog-copy.md

import android.content.Context
import com.sarmad.mealin.catalog.CatalogSqlDriver
import com.sarmad.mealin.catalog.openReadOnlyCatalog
import com.sarmad.mealin.catalog.openWritableSqlite

fun openInstalledDatabases(context: Context): InstalledDatabases {
    val installed = openReadOnlyCatalog(context.filesDir.absolutePath)
    val userDriver = writableDriver(context.getDatabasePath("user.db").absolutePath)
    val waterDriver = writableDriver(context.getDatabasePath("water.db").absolutePath)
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
