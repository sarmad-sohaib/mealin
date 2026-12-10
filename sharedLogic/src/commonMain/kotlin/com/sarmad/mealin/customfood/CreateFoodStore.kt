package com.sarmad.mealin.customfood

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// Ids: docs/decisions/2026-11-30-locale-tag-and-long-ids.md
// The stored numbers are the ones the person entered. This store does not scale them.

import com.sarmad.mealin.seam.IdGenerator
import com.sarmad.mealin.seam.firstCustomFoodId
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CreateFoodState(
    val savedName: String = "",
    val myFoods: List<String> = emptyList(),
)

sealed interface CreateFoodIntent {
    data class Save(
        val name: String,
        val calories: Float,
        val protein: Float,
        val carbs: Float,
        val fat: Float,
        val servingQuantity: Float,
    ) : CreateFoodIntent
}

class CreateFoodStore(
    private val foods: CustomFoodRepository,
    private val clock: Clock,
    private val userId: Long,
) {
    private val stateFlow = MutableStateFlow(
        CreateFoodState(myFoods = names()),
    )
    val state: StateFlow<CreateFoodState> = stateFlow.asStateFlow()

    suspend fun apply(intent: CreateFoodIntent) {
        when (intent) {
            is CreateFoodIntent.Save -> save(intent)
        }
    }

    private fun save(intent: CreateFoodIntent.Save) {
        val name = intent.name.trim()
        if (
            name.isEmpty() ||
            intent.calories < 0f ||
            intent.protein < 0f ||
            intent.carbs < 0f ||
            intent.fat < 0f ||
            intent.servingQuantity <= 0f
        ) {
            return
        }
        val writer = CustomFoodStore(
            foods = foods,
            ids = IdGenerator { nextFoodId() },
            clock = clock,
        )
        val created = writer.create(
            food = NewCustomFood(
                userId = userId,
                name = name,
                imageId = null,
                brand = null,
                calories = intent.calories,
                protein = intent.protein,
                carbs = intent.carbs,
                fat = intent.fat,
                category = null,
                upcCode = null,
            ),
        )
        writer.saveServing(
            serving = NewCustomServing(
                foodId = created.id,
                unitName = gramUnit,
                unitNamePlural = gramUnits,
                quantity = intent.servingQuantity,
                gramWeight = oneGram,
                abbreviation = gramAbbreviation,
            ),
        )
        writer.saveNutrients(
            foodId = created.id,
            details = CustomNutrientInput(
                macros = CustomNutrientMacros(
                    calories = intent.calories,
                    protein = intent.protein,
                    carbs = intent.carbs,
                    fat = intent.fat,
                ),
            ),
        )
        stateFlow.value = CreateFoodState(
            savedName = created.name,
            myFoods = names(),
        )
    }

    private fun nextFoodId(): Long {
        val highest = foods.allFoods().maxOfOrNull { food -> food.id } ?: 0L
        return maxOf(highest + 1L, firstCustomFoodId)
    }

    private fun names(): List<String> = foods.allFoods().map { food -> food.name }
}

private const val gramUnit = "gram"
private const val gramUnits = "grams"
private const val gramAbbreviation = "g"
private const val oneGram = 1f
