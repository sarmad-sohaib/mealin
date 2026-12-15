package com.sarmad.mealin.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogSchemaTest {

    @Test
    fun foodId2Has89Kilocalories() {
        val driver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(driver)
        insertCatalogFixture(driver)
        val calories = CatalogDatabase(driver).foodQueries.foodById(id = 2L).executeAsOne()

        assertEquals(89.0, calories)
        driver.close()
    }

    @Test
    fun bananaSearchReturnsFoodId2() {
        val driver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(driver)
        insertCatalogFixture(driver)
        val ids = foodIdsMatching(driver, "banana")

        assertTrue(2L in ids)
        driver.close()
    }

    @Test
    fun userMigration1CreatesNoFeatureTables() {
        val driver = inMemorySqlDriver()
        // Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md
        // Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md
        // Weight rows: docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md
        // Activity log: docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md
        // Custom food: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
        // Bookmark rows: docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md
        // Forkue text ids: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
        // Schema.create builds version 8. Migration 1 is still this empty step.
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 0,
            newVersion = 1,
        )
        val names = tableNames(driver)

        assertEquals(8L, UserDatabase.Schema.version)
        assertTrue("UserProfile" !in names)
        assertTrue("UserPreference" !in names)
        assertTrue("WaterLog" !in names)
        assertTrue("MealFoodLog" !in names)
        assertTrue("WeightLog" !in names)
        assertTrue("activityLog" !in names)
        assertTrue("CustomFood" !in names)
        assertTrue("CustomFoodMeasurement" !in names)
        assertTrue("CustomNutrientMacros" !in names)
        assertTrue("CustomNutrientMinerals" !in names)
        assertTrue("CustomNutrientVitamins" !in names)
        assertTrue("CustomNutrientFattyAcids" !in names)
        assertTrue("CustomMeal" !in names)
        assertTrue("CustomMealFood" !in names)
        assertTrue("Bookmark" !in names)
        driver.close()
    }
}

private fun insertCatalogFixture(driver: SqlDriver) {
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
            INSERT INTO FoodMeasurement(foodId, unitName, quantity, gramWeight)
            VALUES (?, ?, ?, ?)
        """.trimIndent(),
        parameters = 4,
        binders = {
            bindLong(0, 2L)
            bindString(1, "Each")
            bindDouble(2, 1.0)
            bindDouble(3, 1.18)
        },
    )
    driver.execute(
        identifier = null,
        sql = "INSERT INTO FoodFTS(FoodFTS) VALUES('rebuild')",
        parameters = 0,
    )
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

private fun tableNames(driver: SqlDriver): Set<String> {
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
