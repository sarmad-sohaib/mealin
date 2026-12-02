package com.sarmad.mealin.foodlog

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlin.time.Clock
import kotlin.time.Instant

internal fun insertThreeFoodFixture(driver: SqlDriver) {
    createFoodFtsTriggers(driver)
    insertFood(
        driver = driver,
        id = 2L,
        name = "Banana, Medium, 7\" - 7 7/8\" Long",
        calories = 89.0,
        protein = 1.09,
        carbs = 22.84,
        fat = 0.33,
    )
    insertFood(
        driver = driver,
        id = 3L,
        name = "Banana chips",
        calories = 519.0,
        protein = 2.3,
        carbs = 58.4,
        fat = 33.6,
    )
    insertFood(
        driver = driver,
        id = 4L,
        name = "Smoothie, banana",
        calories = 120.0,
        protein = 2.0,
        carbs = 24.0,
        fat = 1.0,
    )
    driver.execute(
        identifier = null,
        sql = """
            INSERT INTO FoodMeasurement(id, foodId, unitName, quantity, gramWeight)
            VALUES (?, ?, ?, ?, ?)
        """.trimIndent(),
        parameters = 5,
        binders = {
            bindLong(0, 3L)
            bindLong(1, 2L)
            bindString(2, "Each")
            bindDouble(3, 1.0)
            bindDouble(4, 1.18)
        },
    )
    driver.execute(
        identifier = null,
        sql = "INSERT INTO FoodFTS(FoodFTS) VALUES('rebuild')",
        parameters = 0,
    )
}

internal fun tableNames(driver: SqlDriver): Set<String> {
    return driver.executeQuery(
        identifier = null,
        sql = "SELECT name FROM sqlite_master WHERE type = 'table'",
        mapper = { cursor ->
            val names = mutableListOf<String>()
            while (cursor.next().value) {
                val name = cursor.getString(0)
                if (name != null) {
                    names += name
                }
            }
            QueryResult.Value(names)
        },
        parameters = 0,
    ).value.toSet()
}

internal fun foreignKeyColumns(driver: SqlDriver, table: String): List<Pair<String, String>> {
    return driver.executeQuery(
        identifier = null,
        sql = "PRAGMA foreign_key_list($table)",
        mapper = { cursor ->
            val keys = mutableListOf<Pair<String, String>>()
            while (cursor.next().value) {
                val parent = cursor.getString(2) ?: error("foreign key has no parent")
                val column = cursor.getString(3) ?: error("foreign key has no column")
                keys += parent to column
            }
            QueryResult.Value(keys)
        },
        parameters = 0,
    ).value
}

internal class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}

private fun createFoodFtsTriggers(driver: SqlDriver) {
    listOf(
        """
        CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_FoodFTS_BEFORE_UPDATE
        BEFORE UPDATE ON Food
        BEGIN
          DELETE FROM FoodFTS WHERE docid = OLD.rowid;
        END
        """.trimIndent(),
        """
        CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_FoodFTS_BEFORE_DELETE
        BEFORE DELETE ON Food
        BEGIN
          DELETE FROM FoodFTS WHERE docid = OLD.rowid;
        END
        """.trimIndent(),
        """
        CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_FoodFTS_AFTER_UPDATE
        AFTER UPDATE ON Food
        BEGIN
          INSERT INTO FoodFTS(docid, name) VALUES (NEW.rowid, NEW.name);
        END
        """.trimIndent(),
        """
        CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_FoodFTS_AFTER_INSERT
        AFTER INSERT ON Food
        BEGIN
          INSERT INTO FoodFTS(docid, name) VALUES (NEW.rowid, NEW.name);
        END
        """.trimIndent(),
    ).forEach { sql ->
        driver.execute(
            identifier = null,
            sql = sql,
            parameters = 0,
        )
    }
}

private fun insertFood(
    driver: SqlDriver,
    id: Long,
    name: String,
    calories: Double,
    protein: Double,
    carbs: Double,
    fat: Double,
) {
    driver.execute(
        identifier = null,
        sql = """
            INSERT INTO Food(
                id, name, calories, protein, carbs, fat, createdAt, updatedAt, userId
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """.trimIndent(),
        parameters = 9,
        binders = {
            bindLong(0, id)
            bindString(1, name)
            bindDouble(2, calories)
            bindDouble(3, protein)
            bindDouble(4, carbs)
            bindDouble(5, fat)
            bindLong(6, 0L)
            bindLong(7, 0L)
            bindLong(8, 9999L)
        },
    )
}
