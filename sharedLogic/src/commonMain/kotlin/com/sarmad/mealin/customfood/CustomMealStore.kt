package com.sarmad.mealin.customfood

// Custom meals: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Meal date: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// Create meal: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

class CustomMealStore(
    private val meals: CustomMealRepository,
    private val clock: Clock,
) {
    fun create(
        mealName: String,
        mealType: String,
        foods: List<CustomMealFoodDraft>,
        imageId: Long?,
        isScan: Int,
    ): StoredCustomMeal {
        val instant = clock.now()
        val id = meals.insert(
            mealName = mealName,
            mealType = mealType,
            foods = foods,
            imageId = imageId,
            isScan = isScan,
            atEpochMillis = instant.toEpochMilliseconds(),
            date = customMealDate(instant),
        )
        return meals.meal(id) ?: error("Custom meal $id is missing")
    }

    fun meal(id: Long): StoredCustomMeal? = meals.meal(id)

    fun meals(): List<StoredCustomMeal> = meals.meals()

    fun delete(id: Long): Boolean = meals.delete(id)
}

internal fun customMealDate(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
