package com.sarmad.mealin.foodlog

// Day totals: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// The day integer is the stored snapshot, rounded. This test does not call the nutrition functions.

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.home.SqlDelightDayMeals
import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

class StoredDayMealsTest {

    @Test
    fun loggedMealsAreTheStoredDay() = runTest {
        val catalogDriver = inMemorySqlDriver()
        val userDriver = inMemorySqlDriver()
        CatalogDatabase.Schema.create(catalogDriver)
        UserDatabase.Schema.create(userDriver)
        insertThreeFoodFixture(catalogDriver)
        val catalog = CatalogDatabase(catalogDriver)
        val user = UserDatabase(userDriver)
        val instant = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        val store = FoodLogStore(
            search = SqlDelightFoodSearch(catalog),
            meals = SqlDelightMealLogRepository(
                catalog = catalog,
                user = user,
            ),
            clock = FixedClock(instant),
        )

        store.apply(
            FoodLogIntent.LogMeal(
                mealType = "Lunch",
                foodId = 2L,
                servingId = 3L,
                quantity = 1f,
            ),
        )
        val lunch = store.state.value.logged ?: error("lunch was not logged")
        store.apply(
            FoodLogIntent.LogMeal(
                mealType = "snacks",
                foodId = 2L,
                servingId = 3L,
                quantity = 1f,
            ),
        )
        val snacks = store.state.value.logged ?: error("snacks were not logged")
        val day = SqlDelightDayMeals(user = user).forDate(date = utcDay(instant))

        assertEquals(lunch.calories.roundToInt(), day.lunch)
        assertEquals(snacks.calories.roundToInt(), day.snacks)
        assertEquals(0, day.breakfast)
        assertEquals(0, day.dinner)
        assertEquals(day.lunch + day.snacks, day.eaten)
        assertEquals(3L, SqlDelightFoodSearch(catalog).firstServingId(foodId = 2L))
        catalogDriver.close()
        userDriver.close()
    }
}

private fun utcDay(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
