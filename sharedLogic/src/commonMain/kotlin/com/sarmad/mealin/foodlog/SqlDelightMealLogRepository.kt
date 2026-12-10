package com.sarmad.mealin.foodlog

// Snapshot: docs/decisions/2026-11-27-offline-catalog-and-logs.md
// Meal rows: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// Detail: docs/decisions/2026-12-10-meal-detail-reads-the-stored-foods.md

import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.nutrition.getCalculatedCalories
import com.sarmad.mealin.nutrition.getCarbohydratesCalculated
import com.sarmad.mealin.nutrition.getFatCalculated
import com.sarmad.mealin.nutrition.getProteinCalculated

class SqlDelightMealLogRepository(
    private val catalog: CatalogDatabase,
    private val user: UserDatabase,
) : MealLogRepository, MealDetailRepository {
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

    override fun foods(
        mealType: String,
        date: Int,
    ): List<StoredMealFood> {
        val (primary, also) = mealTypes(mealType)
        return user.mealLogQueries.foodsForMeal(
            date = date.toLong(),
            mealType = primary,
            also = also,
        ).executeAsList().map { row ->
            StoredMealFood(
                foodLogId = row.id,
                name = catalog.searchQueries.foodName(id = row.foodId).executeAsOneOrNull().orEmpty(),
                quantity = row.quantity.toFloat(),
                calories = row.calories.toFloat(),
            )
        }
    }

    override fun increase(
        foodLogId: Long,
        atEpochMillis: Long,
    ) {
        val row = loggedFood(foodLogId) ?: return
        writeQuantity(
            row = row,
            quantity = row.quantity + 1f,
            atEpochMillis = atEpochMillis,
        )
    }

    override fun decrease(
        foodLogId: Long,
        atEpochMillis: Long,
    ) {
        val row = loggedFood(foodLogId) ?: return
        if (row.quantity <= 1f) {
            return
        }
        writeQuantity(
            row = row,
            quantity = row.quantity - 1f,
            atEpochMillis = atEpochMillis,
        )
    }

    override fun remove(
        foodLogId: Long,
        atEpochMillis: Long,
    ) {
        val row = loggedFood(foodLogId) ?: return
        user.transaction {
            user.mealLogQueries.deleteMealFood(id = foodLogId)
            refreshMeal(
                mealId = row.mealId,
                atEpochMillis = atEpochMillis,
            )
        }
    }

    private fun writeQuantity(
        row: LoggedFood,
        quantity: Float,
        atEpochMillis: Long,
    ) {
        user.transaction {
            user.mealLogQueries.updateMealFood(
                quantity = quantity.toDouble(),
                calories = scaled(
                    stored = row.calories,
                    from = row.quantity,
                    to = quantity,
                ),
                protein = scaled(
                    stored = row.protein,
                    from = row.quantity,
                    to = quantity,
                ),
                fat = scaled(
                    stored = row.fat,
                    from = row.quantity,
                    to = quantity,
                ),
                carbohydrates = scaled(
                    stored = row.carbohydrates,
                    from = row.quantity,
                    to = quantity,
                ),
                updatedAt = atEpochMillis,
                id = row.foodLogId,
            )
            refreshMeal(
                mealId = row.mealId,
                atEpochMillis = atEpochMillis,
            )
        }
    }

    private fun refreshMeal(
        mealId: Long,
        atEpochMillis: Long,
    ) {
        val count = user.mealLogQueries.foodCountOnMeal(mealId = mealId).executeAsOne()
        if (count == 0L) {
            user.mealLogQueries.deleteMeal(id = mealId)
            return
        }
        val totals = user.mealLogQueries.sumFoodsOnMeal(mealId = mealId).executeAsOne()
        user.mealLogQueries.updateMealTotals(
            totalCalories = totals.calories,
            totalProtein = totals.protein,
            totalFat = totals.fat,
            totalCarbohydrates = totals.carbohydrates,
            updatedAt = atEpochMillis,
            id = mealId,
        )
    }
}

private fun mealTypes(mealType: String): Pair<String, String> {
    return when (val type = mealType.lowercase()) {
        "snack", "snacks" -> "snack" to "snacks"
        else -> type to type
    }
}

private fun scaled(
    stored: Float,
    from: Float,
    to: Float,
): Double {
    if (from == 0f) {
        return stored.toDouble()
    }
    return (stored * (to / from)).toDouble()
}

private const val mealLogUserId = 1L
