package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// The inserted calories are the arguments. This file does not read the catalog.

import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.foodlog.LoggedFood

class SqlDelightStoredFoodLog(
    private val user: UserDatabase,
) : StoredFoodLog {
    override fun log(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        calories: Float,
        protein: Float,
        fat: Float,
        carbohydrates: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood {
        user.transaction {
            user.mealLogQueries.insertMeal(
                userId = storedFoodUserId,
                mealType = mealType.trim().lowercase(),
                totalCalories = calories.toDouble(),
                totalProtein = protein.toDouble(),
                totalFat = fat.toDouble(),
                totalCarbohydrates = carbohydrates.toDouble(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
                date = date.toLong(),
            )
            val mealId = user.mealLogQueries.lastInsertedId().executeAsOne()
            user.mealLogQueries.insertMealFood(
                mealId = mealId,
                foodId = foodId,
                servingId = servingId,
                quantity = quantity.toDouble(),
                calories = calories.toDouble(),
                protein = protein.toDouble(),
                fat = fat.toDouble(),
                carbohydrates = carbohydrates.toDouble(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
                date = date.toLong(),
            )
        }
        val foodLogId = user.mealLogQueries.lastInsertedId().executeAsOne()
        val row = user.mealLogQueries.loggedFood(id = foodLogId).executeAsOne()
        return LoggedFood(
            mealId = row.mealId,
            foodLogId = row.id,
            foodId = row.foodId,
            servingId = row.servingId,
            quantity = row.quantity.toFloat(),
            calories = row.calories.toFloat(),
            protein = row.protein.toFloat(),
            fat = row.fat.toFloat(),
            carbohydrates = row.carbohydrates.toFloat(),
        )
    }
}

private const val storedFoodUserId = 1L
