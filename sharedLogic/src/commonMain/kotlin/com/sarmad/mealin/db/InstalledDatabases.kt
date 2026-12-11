package com.sarmad.mealin.db

// User database: docs/decisions/2026-11-27-sqldelight-for-both-databases.md
// Catalog copy: docs/decisions/2026-11-27-expect-actual-catalog-copy.md

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema

class InstalledDatabases(
    val catalog: CatalogDatabase,
    val user: UserDatabase,
    val water: WaterDatabase,
    val catalogDriver: SqlDriver,
    val userDriver: SqlDriver,
)

internal fun SqlDriver.ensureSchema(schema: SqlSchema<QueryResult.Value<Unit>>) {
    val version = userVersion()
    when {
        version == 0L -> schema.create(this).value
        version < schema.version -> schema.migrate(
            driver = this,
            oldVersion = version,
            newVersion = schema.version,
        ).value
        else -> return
    }
    execute(
        identifier = null,
        sql = "PRAGMA user_version = ${schema.version}",
        parameters = 0,
    )
}

private fun SqlDriver.userVersion(): Long {
    return executeQuery(
        identifier = null,
        sql = "PRAGMA user_version",
        mapper = { cursor ->
            val hasRow = cursor.next().value
            check(hasRow) { "PRAGMA user_version returned no row" }
            QueryResult.Value(cursor.getLong(0) ?: 0L)
        },
        parameters = 0,
        binders = null,
    ).value
}
