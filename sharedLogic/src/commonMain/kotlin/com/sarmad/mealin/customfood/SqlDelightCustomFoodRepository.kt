package com.sarmad.mealin.customfood

// Custom food rows: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md

import com.sarmad.mealin.db.UserDatabase

class SqlDelightCustomFoodRepository(
    private val user: UserDatabase,
) : CustomFoodRepository {
    override fun insert(
        id: Long,
        food: NewCustomFood,
        createdAt: Long,
        updatedAt: Long,
    ) {
        user.customFoodQueries.insertFood(
            id = id,
            userId = food.userId,
            name = food.name,
            imageId = food.imageId,
            brand = food.brand,
            calories = food.calories.toDouble(),
            protein = food.protein.toDouble(),
            carbs = food.carbs.toDouble(),
            fat = food.fat.toDouble(),
            category = food.category,
            upcCode = food.upcCode,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    override fun food(id: Long): CustomFood? {
        val row = user.customFoodQueries.foodById(id = id).executeAsOneOrNull() ?: return null
        return CustomFood(
            id = row.id,
            userId = row.userId,
            name = row.name,
            imageId = row.imageId,
            brand = row.brand,
            calories = row.calories.toFloat(),
            protein = row.protein.toFloat(),
            carbs = row.carbs.toFloat(),
            fat = row.fat.toFloat(),
            category = row.category,
            upcCode = row.upcCode,
            createdAt = row.createdAt,
            updatedAt = row.updatedAt,
        )
    }

    override fun allFoods(): List<CustomFood> {
        return user.customFoodQueries.allFoods().executeAsList().map { row ->
            CustomFood(
                id = row.id,
                userId = row.userId,
                name = row.name,
                imageId = row.imageId,
                brand = row.brand,
                calories = row.calories.toFloat(),
                protein = row.protein.toFloat(),
                carbs = row.carbs.toFloat(),
                fat = row.fat.toFloat(),
                category = row.category,
                upcCode = row.upcCode,
                createdAt = row.createdAt,
                updatedAt = row.updatedAt,
            )
        }
    }

    override fun insertServing(serving: NewCustomServing): CustomServing {
        val id = user.transactionWithResult {
            user.customFoodMeasurementQueries.insertServing(
                foodId = serving.foodId,
                unitName = serving.unitName,
                unitNamePlural = serving.unitNamePlural,
                quantity = serving.quantity?.toDouble(),
                gramWeight = serving.gramWeight?.toDouble(),
                abbreviation = serving.abbreviation,
            )
            user.customFoodMeasurementQueries.lastInsertedId().executeAsOne()
        }
        return servings(serving.foodId).first { it.id == id }
    }

    override fun servings(foodId: Long): List<CustomServing> {
        return user.customFoodMeasurementQueries.servingsForFood(foodId = foodId)
            .executeAsList()
            .map { row ->
                CustomServing(
                    id = row.id,
                    foodId = row.foodId,
                    unitName = row.unitName,
                    unitNamePlural = row.unitNamePlural,
                    quantity = row.quantity?.toFloat(),
                    gramWeight = row.gramWeight?.toFloat(),
                    abbreviation = row.abbreviation,
                )
            }
    }

    override fun insertNutrients(
        foodId: Long,
        details: CustomNutrientInput,
        atEpochMillis: Long,
    ): Boolean {
        if (food(foodId) == null) {
            return false
        }
        val macros = details.macros
        val minerals = details.minerals
        val vitamins = details.vitamins
        val fattyAcids = details.fattyAcids
        user.transaction {
            user.customNutrientQueries.insertMacros(
                foodId = foodId,
                calories = macros.calories.toDouble(),
                protein = macros.protein.toDouble(),
                carbs = macros.carbs.toDouble(),
                fat = macros.fat.toDouble(),
                fiber = macros.fiber?.toDouble(),
                starch = macros.starch?.toDouble(),
                cholesterol = macros.cholesterol?.toDouble(),
                sugars = macros.sugars?.toDouble(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
            )
            user.customNutrientQueries.insertMinerals(
                foodId = foodId,
                calcium = minerals.calcium?.toDouble(),
                iron = minerals.iron?.toDouble(),
                magnesium = minerals.magnesium?.toDouble(),
                potassium = minerals.potassium?.toDouble(),
                zinc = minerals.zinc?.toDouble(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
            )
            user.customNutrientQueries.insertVitamins(
                foodId = foodId,
                vitaminA = vitamins.vitaminA?.toDouble(),
                vitaminB12 = vitamins.vitaminB12?.toDouble(),
                vitaminB6 = vitamins.vitaminB6?.toDouble(),
                vitaminC = vitamins.vitaminC?.toDouble(),
                vitaminD = vitamins.vitaminD?.toDouble(),
                vitaminE = vitamins.vitaminE?.toDouble(),
                vitaminK = vitamins.vitaminK?.toDouble(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
            )
            user.customNutrientQueries.insertFattyAcids(
                foodId = foodId,
                omega3 = fattyAcids.omega3?.toDouble(),
                omega6 = fattyAcids.omega6?.toDouble(),
                saturatedFats = fattyAcids.saturatedFats?.toDouble(),
                monounsaturatedFats = fattyAcids.monounsaturatedFats?.toDouble(),
                polyunsaturatedFats = fattyAcids.polyunsaturatedFats?.toDouble(),
                createdAt = atEpochMillis,
                updatedAt = atEpochMillis,
            )
        }
        return true
    }

    override fun nutrients(foodId: Long): CustomNutrientDetails? {
        val macros = user.customNutrientQueries.macrosForFood(foodId = foodId)
            .executeAsOneOrNull()
            ?: return null
        val minerals = user.customNutrientQueries.mineralsForFood(foodId = foodId)
            .executeAsOneOrNull()
            ?: return null
        val vitamins = user.customNutrientQueries.vitaminsForFood(foodId = foodId)
            .executeAsOneOrNull()
            ?: return null
        val fattyAcids = user.customNutrientQueries.fattyAcidsForFood(foodId = foodId)
            .executeAsOneOrNull()
            ?: return null
        return CustomNutrientDetails(
            macros = StoredNutrientMacros(
                id = macros.id,
                foodId = macros.foodId,
                calories = macros.calories.toFloat(),
                protein = macros.protein.toFloat(),
                carbs = macros.carbs.toFloat(),
                fat = macros.fat.toFloat(),
                fiber = macros.fiber?.toFloat(),
                starch = macros.starch?.toFloat(),
                cholesterol = macros.cholesterol?.toFloat(),
                sugars = macros.sugars?.toFloat(),
                createdAt = macros.createdAt,
                updatedAt = macros.updatedAt,
            ),
            minerals = StoredNutrientMinerals(
                id = minerals.id,
                foodId = minerals.foodId,
                calcium = minerals.calcium?.toFloat(),
                iron = minerals.iron?.toFloat(),
                magnesium = minerals.magnesium?.toFloat(),
                potassium = minerals.potassium?.toFloat(),
                zinc = minerals.zinc?.toFloat(),
                createdAt = minerals.createdAt,
                updatedAt = minerals.updatedAt,
            ),
            vitamins = StoredNutrientVitamins(
                id = vitamins.id,
                foodId = vitamins.foodId,
                vitaminA = vitamins.vitaminA?.toFloat(),
                vitaminB12 = vitamins.vitaminB12?.toFloat(),
                vitaminB6 = vitamins.vitaminB6?.toFloat(),
                vitaminC = vitamins.vitaminC?.toFloat(),
                vitaminD = vitamins.vitaminD?.toFloat(),
                vitaminE = vitamins.vitaminE?.toFloat(),
                vitaminK = vitamins.vitaminK?.toFloat(),
                createdAt = vitamins.createdAt,
                updatedAt = vitamins.updatedAt,
            ),
            fattyAcids = StoredNutrientFattyAcids(
                id = fattyAcids.id,
                foodId = fattyAcids.foodId,
                omega3 = fattyAcids.omega3?.toFloat(),
                omega6 = fattyAcids.omega6?.toFloat(),
                saturatedFats = fattyAcids.saturatedFats?.toFloat(),
                monounsaturatedFats = fattyAcids.monounsaturatedFats?.toFloat(),
                polyunsaturatedFats = fattyAcids.polyunsaturatedFats?.toFloat(),
                createdAt = fattyAcids.createdAt,
                updatedAt = fattyAcids.updatedAt,
            ),
        )
    }
}
