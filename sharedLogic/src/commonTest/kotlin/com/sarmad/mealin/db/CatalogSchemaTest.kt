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
        val ids = CatalogDatabase(driver).foodQueries.searchFoodIds(query = "banana").executeAsList()

        assertTrue(2L in ids)
        driver.close()
    }

    @Test
    fun userMigration1CreatesNoFeatureTables() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val names = tableNames(driver)

        assertEquals(1L, userVersion(driver))
        assertTrue("WaterLog" !in names)
        assertTrue("MealFoodLog" !in names)
        assertTrue("WeightLog" !in names)
        driver.close()
    }
}

private fun insertCatalogFixture(driver: SqlDriver) {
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

private fun userVersion(driver: SqlDriver): Long {
    return driver.executeQuery(
        identifier = null,
        sql = "PRAGMA user_version",
        mapper = { cursor ->
            check(cursor.next().value)
            QueryResult.Value(cursor.getLong(0) ?: error("user_version was null"))
        },
        parameters = 0,
    ).value
}
