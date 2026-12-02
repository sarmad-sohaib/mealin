package com.sarmad.mealin.foodlog

// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md
// Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md

import app.cash.sqldelight.db.QueryResult
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.nutrition.getCalculatedCalories
import com.sarmad.mealin.nutrition.getCarbohydratesCalculated
import com.sarmad.mealin.nutrition.getFatCalculated
import com.sarmad.mealin.nutrition.getProteinCalculated
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MealLogSnapshotTest {

    @Test
    fun loggedRowKeepsTheOriginalCaloriesAfterTheCatalogChanges() = runTest {
        val catalogDriver = inMemorySqlDriver()
        val userDriver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(catalogDriver)
        UserDatabase.Schema.create(userDriver)
        insertThreeFoodFixture(catalogDriver)
        val catalog = CatalogDatabase(catalogDriver)
        val meals = SqlDelightMealLogRepository(
            catalog = catalog,
            user = UserDatabase(userDriver),
        )
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(catalog),
            meals = meals,
            clock = FixedClock(Instant.fromEpochMilliseconds(1_700_000_000_000L)),
        )

        store.apply(
            FoodLogIntent.LogMeal(
                mealType = "Breakfast",
                foodId = 2L,
                servingId = 3L,
                quantity = 2f,
            ),
        )
        val logged = store.state.value.logged ?: error("meal was not logged")
        val expectedCalories = getCalculatedCalories(
            quantityActual = 1f,
            quantityUser = 2f,
            gramWeight = 1.18f,
            caloriesActual = 89f,
        )
        val expectedProtein = getProteinCalculated(
            quantityActual = 1f,
            quantityUser = 2f,
            gramWeight = 1.18f,
            proteinActual = 1.09f,
        )
        val expectedFat = getFatCalculated(
            quantityActual = 1f,
            quantityUser = 2f,
            gramWeight = 1.18f,
            fatActual = 0.33f,
        )
        val expectedCarbohydrates = getCarbohydratesCalculated(
            quantityActual = 1f,
            quantityUser = 2f,
            gramWeight = 1.18f,
            carbohydratesActual = 22.84f,
        )
        assertLoggedFood(
            logged = logged,
            calories = expectedCalories,
            protein = expectedProtein,
            fat = expectedFat,
            carbohydrates = expectedCarbohydrates,
        )
        assertEquals(listOf("MealLog" to "mealId"), foreignKeyColumns(userDriver, "MealFoodLog"))

        catalogDriver.execute(
            identifier = null,
            sql = "UPDATE Food SET calories = ? WHERE id = ?",
            parameters = 2,
            binders = {
                bindDouble(0, 10.0)
                bindLong(1, 2L)
            },
        )
        val catalogCalories = catalogDriver.executeQuery(
            identifier = null,
            sql = "SELECT calories FROM Food WHERE id = ?",
            mapper = { cursor ->
                check(cursor.next().value)
                QueryResult.Value(cursor.getDouble(0))
            },
            parameters = 1,
            binders = {
                bindLong(0, 2L)
            },
        ).value
        val stored = meals.loggedFood(foodLogId = logged.foodLogId) ?: error("logged row is missing")

        assertEquals(10.0, catalogCalories)
        assertLoggedFood(
            logged = stored,
            calories = expectedCalories,
            protein = expectedProtein,
            fat = expectedFat,
            carbohydrates = expectedCarbohydrates,
        )
        assertTrue(
            stored.calories != getCalculatedCalories(
                quantityActual = 1f,
                quantityUser = 2f,
                gramWeight = 1.18f,
                caloriesActual = 10f,
            ),
        )
        catalogDriver.close()
        userDriver.close()
    }

    @Test
    fun migrationFromTheProfileVersionCreatesMealTables() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 0,
            newVersion = 1,
        )
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 1,
            newVersion = 2,
        )
        val before = tableNames(driver)
        assertTrue("MealLog" !in before)
        assertTrue("MealFoodLog" !in before)
        assertTrue("RecentFood" !in before)

        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 2,
            newVersion = 3,
        )
        val after = tableNames(driver)

        assertTrue("MealLog" in after)
        assertTrue("MealFoodLog" in after)
        assertTrue("RecentFood" in after)
        driver.close()
    }
}

private fun assertLoggedFood(
    logged: LoggedFood,
    calories: Float,
    protein: Float,
    fat: Float,
    carbohydrates: Float,
) {
    assertEquals(2L, logged.foodId)
    assertEquals(3L, logged.servingId)
    assertEquals(2f, logged.quantity)
    assertEquals(calories, logged.calories)
    assertEquals(protein, logged.protein)
    assertEquals(fat, logged.fat)
    assertEquals(carbohydrates, logged.carbohydrates)
}
