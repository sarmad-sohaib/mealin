package com.sarmad.mealin.customfood

// Custom food rows: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md
// Ids: docs/decisions/2026-11-30-locale-tag-and-long-ids.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

import com.sarmad.mealin.seam.IdGenerator
import com.sarmad.mealin.seam.firstCustomFoodId
import kotlin.time.Clock

class CustomFoodStore(
    private val foods: CustomFoodRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    fun create(food: NewCustomFood): CustomFood {
        val id = ids.next()
        if (id < firstCustomFoodId) {
            throw IllegalArgumentException(
                "Custom food id $id is below $firstCustomFoodId",
            )
        }
        val atEpochMillis = clock.now().toEpochMilliseconds()
        foods.insert(
            id = id,
            food = food,
            createdAt = atEpochMillis,
            updatedAt = atEpochMillis,
        )
        return foods.food(id) ?: error("Custom food $id is missing")
    }

    fun food(id: Long): CustomFood? = foods.food(id)

    fun saveServing(serving: NewCustomServing): CustomServing = foods.insertServing(serving)

    fun servings(foodId: Long): List<CustomServing> = foods.servings(foodId)

    fun saveNutrients(
        foodId: Long,
        details: CustomNutrientInput,
    ): Boolean {
        return foods.insertNutrients(
            foodId = foodId,
            details = details,
            atEpochMillis = clock.now().toEpochMilliseconds(),
        )
    }

    fun nutrients(foodId: Long): CustomNutrientDetails? = foods.nutrients(foodId)
}
