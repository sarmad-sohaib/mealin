package com.sarmad.mealin.foodlog

// Detail: docs/decisions/2026-12-10-meal-detail-reads-the-stored-foods.md
// The doubled line is the stored snapshot. The changed catalog calories are not.

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.home.SqlDelightDayMeals
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.nutrition.getCalculatedCalories
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

class MealDetailTest {

    @Test
    fun changingTheAmountScalesTheStoredSnapshot() = runTest {
        val catalogDriver = inMemorySqlDriver()
        val userDriver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(catalogDriver)
        UserDatabase.Schema.create(userDriver)
        insertThreeFoodFixture(catalogDriver)
        val catalog = CatalogDatabase(catalogDriver)
        val user = UserDatabase(userDriver)
        val instant = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        val date = utcDay(instant)
        val meals = SqlDelightMealLogRepository(
            catalog = catalog,
            user = user,
        )
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(catalog),
            meals = meals,
            clock = FixedClock(instant),
        )
        val detail = MealDetailStore(
            meals = meals,
            day = SqlDelightDayMeals(user = user),
            clock = FixedClock(instant),
        )
        val day = SqlDelightDayMeals(user = user)

        store.apply(
            FoodLogIntent.LogMeal(
                mealType = "Lunch",
                foodId = 2L,
                servingId = 3L,
                quantity = 1f,
            ),
        )
        val logged = store.state.value.logged ?: error("lunch was not logged")
        detail.apply(
            MealDetailIntent.Show(
                mealType = "Lunch",
                date = date,
            ),
        )
        val food = detail.state.value.foods.single()

        assertEquals(mediumBananaName, food.name)
        assertEquals("1", food.quantityText)
        assertEquals(logged.calories, food.calories, absoluteTolerance = 0.01f)
        assertEquals(food.calories.roundToInt(), detail.state.value.calories)
        assertEquals(detail.state.value.calories, day.forDate(date).lunch)

        detail.apply(MealDetailIntent.Decrease(foodLogId = food.foodLogId))
        assertEquals("1", detail.state.value.foods.single().quantityText)
        assertEquals(logged.calories, detail.state.value.foods.single().calories, absoluteTolerance = 0.01f)

        catalogDriver.execute(
            identifier = null,
            sql = "UPDATE Food SET calories = ? WHERE id = ?",
            parameters = 2,
            binders = {
                bindDouble(0, 10.0)
                bindLong(1, 2L)
            },
        )
        detail.apply(MealDetailIntent.Increase(foodLogId = food.foodLogId))
        val scaled = detail.state.value.foods.single()
        val fresh = getCalculatedCalories(
            quantityActual = 1f,
            quantityUser = 2f,
            gramWeight = 1.18f,
            caloriesActual = 10f,
        )

        assertEquals("2", scaled.quantityText)
        assertEquals(logged.calories * 2f, scaled.calories, absoluteTolerance = 0.05f)
        assertTrue(abs(scaled.calories - fresh) > 1f)
        assertEquals(scaled.calories.roundToInt(), detail.state.value.calories)
        assertEquals(detail.state.value.calories, day.forDate(date).lunch)
        assertEquals(0, day.forDate(date).breakfast)

        detail.apply(MealDetailIntent.Decrease(foodLogId = food.foodLogId))
        assertEquals("1", detail.state.value.foods.single().quantityText)
        assertEquals(logged.calories, detail.state.value.foods.single().calories, absoluteTolerance = 0.05f)

        detail.apply(MealDetailIntent.Remove(foodLogId = food.foodLogId))
        assertTrue(detail.state.value.foods.isEmpty())
        assertEquals(0, detail.state.value.calories)
        assertEquals(0, day.forDate(date).lunch)
        assertNull(meals.loggedFood(foodLogId = food.foodLogId))
        catalogDriver.close()
        userDriver.close()
    }

    @Test
    fun snackPageReadsTheStoredSnacksType() = runTest {
        val catalogDriver = inMemorySqlDriver()
        val userDriver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(catalogDriver)
        UserDatabase.Schema.create(userDriver)
        insertThreeFoodFixture(catalogDriver)
        val catalog = CatalogDatabase(catalogDriver)
        val user = UserDatabase(userDriver)
        val instant = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        val date = utcDay(instant)
        val meals = SqlDelightMealLogRepository(
            catalog = catalog,
            user = user,
        )
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(catalog),
            meals = meals,
            clock = FixedClock(instant),
        )
        val detail = MealDetailStore(
            meals = meals,
            day = SqlDelightDayMeals(user = user),
            clock = FixedClock(instant),
        )

        store.apply(
            FoodLogIntent.LogMeal(
                mealType = "snacks",
                foodId = 2L,
                servingId = 3L,
                quantity = 1f,
            ),
        )
        detail.apply(
            MealDetailIntent.Show(
                mealType = "snack",
                date = date,
            ),
        )

        assertEquals(mediumBananaName, detail.state.value.foods.single().name)
        assertEquals(detail.state.value.calories, SqlDelightDayMeals(user = user).forDate(date).snacks)
        assertEquals(0, SqlDelightDayMeals(user = user).forDate(date).lunch)
        catalogDriver.close()
        userDriver.close()
    }
}

private const val mediumBananaName = "Banana, Medium, 7\" - 7 7/8\" Long"

private fun utcDay(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
