package com.sarmad.mealin.foodlog

// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md
// Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.nutrition.getCalculatedCalories
import com.sarmad.mealin.nutrition.getCarbohydratesCalculated
import com.sarmad.mealin.nutrition.getFatCalculated
import com.sarmad.mealin.nutrition.getProteinCalculated

class SqlDelightMealLogRepository(
    private val catalog: CatalogDatabase,
    private val user: UserDatabase,
) : MealLogRepository {
    override fun logMeal(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood {
        val macros = catalog.searchQueries.foodMacros(id = foodId).executeAsOneOrNull()
            ?: error("Food $foodId is not in the catalog")
        val serving = catalog.searchQueries.servingForLog(
            servingId = servingId,
            foodId = foodId,
        ).executeAsOneOrNull() ?: error("Serving $servingId is not on food $foodId")
        val quantityActual = serving.quantity?.toFloat() ?: 0f
        val gramWeight = serving.gramWeight?.toFloat() ?: 0f
        val calories = getCalculatedCalories(
            quantityActual = quantityActual,
            quantityUser = quantity,
            gramWeight = gramWeight,
            caloriesActual = macros.calories.toFloat(),
        )
        val protein = getProteinCalculated(
            quantityActual = quantityActual,
            quantityUser = quantity,
            gramWeight = gramWeight,
            proteinActual = macros.protein.toFloat(),
        )
        val fat = getFatCalculated(
            quantityActual = quantityActual,
            quantityUser = quantity,
            gramWeight = gramWeight,
            fatActual = macros.fat.toFloat(),
        )
        val carbohydrates = getCarbohydratesCalculated(
            quantityActual = quantityActual,
            quantityUser = quantity,
            gramWeight = gramWeight,
            carbohydratesActual = macros.carbs.toFloat(),
        )
        user.transaction {
            user.mealLogQueries.insertMeal(
                userId = mealLogUserId,
                mealType = mealType.lowercase(),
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
        return loggedFood(foodLogId = foodLogId) ?: error("Logged food $foodLogId is missing")
    }

    override fun loggedFood(foodLogId: Long): LoggedFood? {
        val row = user.mealLogQueries.loggedFood(id = foodLogId).executeAsOneOrNull() ?: return null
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

private const val mealLogUserId = 1L
