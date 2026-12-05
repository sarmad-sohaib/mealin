package com.sarmad.mealin.customfood

// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md
// Custom meals: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.nutrition.getCalculatedCalories
import com.sarmad.mealin.nutrition.getCarbohydratesCalculated
import com.sarmad.mealin.nutrition.getFatCalculated
import com.sarmad.mealin.nutrition.getProteinCalculated

class SqlDelightCustomMealRepository(
    private val catalog: CatalogDatabase,
    private val user: UserDatabase,
) : CustomMealRepository {
    override fun insert(
        mealName: String,
        mealType: String,
        foods: List<CustomMealFoodDraft>,
        imageId: Long?,
        isScan: Int,
        atEpochMillis: Long,
        date: Int,
    ): Long {
        return user.transactionWithResult {
            user.customMealQueries.insertMeal(
                mealName = mealName,
                mealType = mealType,
                isScan = isScan.toLong(),
                imageId = imageId,
            )
            val mealId = user.customMealQueries.lastInsertedId().executeAsOne()
            foods.forEach { food ->
                val snapshot = snapshot(food)
                user.customMealQueries.insertMealFood(
                    customMealId = mealId,
                    foodId = food.foodId,
                    servingId = food.servingId,
                    quantity = food.quantity.toDouble(),
                    calories = snapshot.calories.toDouble(),
                    protein = snapshot.protein.toDouble(),
                    fat = snapshot.fat.toDouble(),
                    carbohydrates = snapshot.carbohydrates.toDouble(),
                    createdAt = atEpochMillis,
                    updatedAt = atEpochMillis,
                    date = date.toLong(),
                )
            }
            mealId
        }
    }

    override fun meal(id: Long): StoredCustomMeal? {
        val row = user.customMealQueries.mealById(id = id).executeAsOneOrNull() ?: return null
        return storedMeal(
            id = row.id,
            mealName = row.mealName,
            mealType = row.mealType,
            isScan = row.isScan,
            imageId = row.imageId,
        )
    }

    override fun meals(): List<StoredCustomMeal> {
        return user.customMealQueries.meals().executeAsList().map { row ->
            storedMeal(
                id = row.id,
                mealName = row.mealName,
                mealType = row.mealType,
                isScan = row.isScan,
                imageId = row.imageId,
            )
        }
    }

    override fun delete(id: Long): Boolean {
        val existing = user.customMealQueries.mealById(id = id).executeAsOneOrNull() ?: return false
        user.transaction {
            user.customMealQueries.deleteMealFoods(customMealId = existing.id)
            user.customMealQueries.deleteMeal(id = existing.id)
        }
        return true
    }

    private fun storedMeal(
        id: Long,
        mealName: String,
        mealType: String,
        isScan: Long,
        imageId: Long?,
    ): StoredCustomMeal {
        val foods = user.customMealQueries.foodsForMeal(customMealId = id).executeAsList().map { row ->
            StoredCustomMealFood(
                id = row.id,
                customMealId = row.customMealId,
                foodId = row.foodId,
                servingId = row.servingId,
                quantity = row.quantity.toFloat(),
                calories = row.calories.toFloat(),
                protein = row.protein.toFloat(),
                fat = row.fat.toFloat(),
                carbohydrates = row.carbohydrates.toFloat(),
                createdAt = row.createdAt,
                updatedAt = row.updatedAt,
                date = row.date.toInt(),
            )
        }
        return StoredCustomMeal(
            id = id,
            mealName = mealName,
            mealType = mealType,
            isScan = isScan.toInt(),
            imageId = imageId,
            foods = foods,
        )
    }

    private fun snapshot(food: CustomMealFoodDraft): MacroSnapshot {
        val macros = catalog.searchQueries.foodMacros(id = food.foodId).executeAsOneOrNull()
            ?: error("Food ${food.foodId} is not in the catalog")
        val serving = catalog.searchQueries.servingForLog(
            servingId = food.servingId,
            foodId = food.foodId,
        ).executeAsOneOrNull() ?: error("Serving ${food.servingId} is not on food ${food.foodId}")
        val quantityActual = serving.quantity?.toFloat() ?: 0f
        val gramWeight = serving.gramWeight?.toFloat() ?: 0f
        return MacroSnapshot(
            calories = getCalculatedCalories(
                quantityActual = quantityActual,
                quantityUser = food.quantity,
                gramWeight = gramWeight,
                caloriesActual = macros.calories.toFloat(),
            ),
            protein = getProteinCalculated(
                quantityActual = quantityActual,
                quantityUser = food.quantity,
                gramWeight = gramWeight,
                proteinActual = macros.protein.toFloat(),
            ),
            fat = getFatCalculated(
                quantityActual = quantityActual,
                quantityUser = food.quantity,
                gramWeight = gramWeight,
                fatActual = macros.fat.toFloat(),
            ),
            carbohydrates = getCarbohydratesCalculated(
                quantityActual = quantityActual,
                quantityUser = food.quantity,
                gramWeight = gramWeight,
                carbohydratesActual = macros.carbs.toFloat(),
            ),
        )
    }
}

private data class MacroSnapshot(
    val calories: Float,
    val protein: Float,
    val fat: Float,
    val carbohydrates: Float,
)
