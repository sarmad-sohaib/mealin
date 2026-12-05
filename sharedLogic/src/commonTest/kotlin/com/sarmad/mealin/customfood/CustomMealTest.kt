package com.sarmad.mealin.customfood

// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md
// Custom meals: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.foodlog.FixedClock
import com.sarmad.mealin.foodlog.foreignKeyColumns
import com.sarmad.mealin.foodlog.insertThreeFoodFixture
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.nutrition.getCalculatedCalories
import com.sarmad.mealin.nutrition.getCarbohydratesCalculated
import com.sarmad.mealin.nutrition.getFatCalculated
import com.sarmad.mealin.nutrition.getProteinCalculated
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

class CustomMealTest {

    @Test
    fun customMealKeepsTheMacroSnapshotAfterTheCatalogChanges() {
        val clockInstant = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        val opened = openMeals(clockInstant)
        val saved = opened.store.create(
            mealName = "Morning bowl",
            mealType = "Breakfast",
            foods = listOf(
                CustomMealFoodDraft(
                    foodId = 2L,
                    servingId = 3L,
                    quantity = 2f,
                ),
            ),
            imageId = null,
            isScan = 0,
        )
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
        val utcDate = clockInstant.toLocalDateTime(TimeZone.UTC).date
        val expectedDate = formatDateToInt(
            day = utcDate.day,
            month = utcDate.month.number,
            year = utcDate.year,
        )

        assertEquals("Morning bowl", saved.mealName)
        assertEquals("Breakfast", saved.mealType)
        assertEquals(0, saved.isScan)
        assertNull(saved.imageId)
        assertStoredFood(
            food = saved.foods.single(),
            customMealId = saved.id,
            calories = expectedCalories,
            protein = expectedProtein,
            fat = expectedFat,
            carbohydrates = expectedCarbohydrates,
            atEpochMillis = clockInstant.toEpochMilliseconds(),
            date = expectedDate,
        )
        assertEquals(
            listOf("CustomMeal" to "customMealId"),
            foreignKeyColumns(opened.userDriver, "CustomMealFood"),
        )

        opened.catalogDriver.execute(
            identifier = null,
            sql = "UPDATE Food SET calories = ? WHERE id = ?",
            parameters = 2,
            binders = {
                bindDouble(0, 10.0)
                bindLong(1, 2L)
            },
        )
        val catalogCalories = opened.catalog.foodQueries.foodById(id = 2L).executeAsOne()
        val stored = opened.store.meal(id = saved.id) ?: error("custom meal is missing")

        assertEquals(10.0, catalogCalories)
        assertStoredFood(
            food = stored.foods.single(),
            customMealId = saved.id,
            calories = expectedCalories,
            protein = expectedProtein,
            fat = expectedFat,
            carbohydrates = expectedCarbohydrates,
            atEpochMillis = clockInstant.toEpochMilliseconds(),
            date = expectedDate,
        )
        assertTrue(
            stored.foods.single().calories != getCalculatedCalories(
                quantityActual = 1f,
                quantityUser = 2f,
                gramWeight = 1.18f,
                caloriesActual = 10f,
            ),
        )
        opened.close()
    }

    @Test
    fun listedMealsIncludeTheStoredFoods() {
        val opened = openMeals(Instant.fromEpochMilliseconds(1_700_000_000_000L))
        val saved = morningBowl(opened.store)
        val listed = opened.store.meals()

        assertEquals(listOf(saved), listed)
        opened.close()
    }

    @Test
    fun deletingACustomMealRemovesTheMealAndItsFoods() {
        val opened = openMeals(Instant.fromEpochMilliseconds(1_700_000_000_000L))
        val saved = morningBowl(opened.store)

        assertEquals(true, opened.store.delete(id = saved.id))
        assertNull(opened.store.meal(id = saved.id))
        assertEquals(emptyList(), opened.store.meals())
        assertEquals(0L, customMealFoodCount(opened.userDriver))
        assertEquals(false, opened.store.delete(id = saved.id))
        opened.close()
    }
}

private fun assertStoredFood(
    food: StoredCustomMealFood,
    customMealId: Long,
    calories: Float,
    protein: Float,
    fat: Float,
    carbohydrates: Float,
    atEpochMillis: Long,
    date: Int,
) {
    assertEquals(customMealId, food.customMealId)
    assertEquals(2L, food.foodId)
    assertEquals(3L, food.servingId)
    assertEquals(2f, food.quantity)
    assertEquals(calories, food.calories)
    assertEquals(protein, food.protein)
    assertEquals(fat, food.fat)
    assertEquals(carbohydrates, food.carbohydrates)
    assertEquals(atEpochMillis, food.createdAt)
    assertEquals(atEpochMillis, food.updatedAt)
    assertEquals(date, food.date)
}

private fun morningBowl(store: CustomMealStore): StoredCustomMeal {
    return store.create(
        mealName = "Morning bowl",
        mealType = "Breakfast",
        foods = listOf(
            CustomMealFoodDraft(
                foodId = 2L,
                servingId = 3L,
                quantity = 2f,
            ),
        ),
        imageId = null,
        isScan = 0,
    )
}

private class OpenedMeals(
    val catalog: CatalogDatabase,
    val catalogDriver: SqlDriver,
    val userDriver: SqlDriver,
    val store: CustomMealStore,
) {
    fun close() {
        catalogDriver.close()
        userDriver.close()
    }
}

private fun openMeals(clockInstant: Instant): OpenedMeals {
    val catalogDriver = inMemorySqlDriver()
    val userDriver = inMemorySqlDriver()
    CatalogDatabase.Schema.create(catalogDriver)
    UserDatabase.Schema.create(userDriver)
    insertThreeFoodFixture(catalogDriver)
    val catalog = CatalogDatabase(catalogDriver)
    return OpenedMeals(
        catalog = catalog,
        catalogDriver = catalogDriver,
        userDriver = userDriver,
        store = CustomMealStore(
            meals = SqlDelightCustomMealRepository(
                catalog = catalog,
                user = UserDatabase(userDriver),
            ),
            clock = FixedClock(clockInstant),
        ),
    )
}

private fun customMealFoodCount(driver: SqlDriver): Long {
    return driver.executeQuery(
        identifier = null,
        sql = "SELECT COUNT(*) FROM CustomMealFood",
        mapper = { cursor ->
            check(cursor.next().value)
            QueryResult.Value(cursor.getLong(0) ?: 0L)
        },
        parameters = 0,
    ).value
}
