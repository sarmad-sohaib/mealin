package com.sarmad.mealin.foodlog

// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md
// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md

data class LoggedFood(
    val mealId: Long,
    val foodLogId: Long,
    val foodId: Long,
    val servingId: Long,
    val quantity: Float,
    val calories: Float,
    val protein: Float,
    val fat: Float,
    val carbohydrates: Float,
)

interface MealLogRepository {
    fun logMeal(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood

    fun loggedFood(foodLogId: Long): LoggedFood?
}
