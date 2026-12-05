package com.sarmad.mealin.customfood

// Custom meals: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

data class CustomMealFoodDraft(
    val foodId: Long,
    val servingId: Long,
    val quantity: Float,
)

data class StoredCustomMealFood(
    val id: Long,
    val customMealId: Long,
    val foodId: Long,
    val servingId: Long,
    val quantity: Float,
    val calories: Float,
    val protein: Float,
    val fat: Float,
    val carbohydrates: Float,
    val createdAt: Long,
    val updatedAt: Long,
    val date: Int,
)

data class StoredCustomMeal(
    val id: Long,
    val mealName: String,
    val mealType: String,
    val isScan: Int,
    val imageId: Long?,
    val foods: List<StoredCustomMealFood>,
)

interface CustomMealRepository {
    fun insert(
        mealName: String,
        mealType: String,
        foods: List<CustomMealFoodDraft>,
        imageId: Long?,
        isScan: Int,
        atEpochMillis: Long,
        date: Int,
    ): Long

    fun meal(id: Long): StoredCustomMeal?

    fun meals(): List<StoredCustomMeal>

    fun delete(id: Long): Boolean
}
