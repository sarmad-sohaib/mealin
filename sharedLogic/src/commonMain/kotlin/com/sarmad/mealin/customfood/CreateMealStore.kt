package com.sarmad.mealin.customfood

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// The meal stores the catalog hit. This store does not scale its calories.

import com.sarmad.mealin.foodlog.FoodSearchHit
import com.sarmad.mealin.foodlog.FoodSearchRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MealDraftFood(
    val foodId: Long,
    val name: String,
    val servingId: Long,
)

data class CreateMealState(
    val results: List<FoodSearchHit> = emptyList(),
    val foods: List<MealDraftFood> = emptyList(),
    val savedName: String = "",
)

sealed interface CreateMealIntent {
    data class Search(
        val query: String,
        val offset: Int,
        val limit: Int,
    ) : CreateMealIntent

    data class AddFood(
        val foodId: Long,
    ) : CreateMealIntent

    data class Save(
        val name: String,
        val mealType: String,
    ) : CreateMealIntent
}

class CreateMealStore(
    private val search: FoodSearchRepository,
    private val meals: CustomMealRepository,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(CreateMealState())
    val state: StateFlow<CreateMealState> = stateFlow.asStateFlow()

    suspend fun apply(intent: CreateMealIntent) {
        when (intent) {
            is CreateMealIntent.Search -> showSearch(intent)
            is CreateMealIntent.AddFood -> add(intent.foodId)
            is CreateMealIntent.Save -> save(intent)
        }
    }

    private fun showSearch(intent: CreateMealIntent.Search) {
        stateFlow.value = stateFlow.value.copy(
            results = search.search(
                query = intent.query,
                offset = intent.offset,
                limit = intent.limit,
            ),
        )
    }

    private fun add(foodId: Long) {
        val current = stateFlow.value
        val hit = current.results.firstOrNull { result -> result.id == foodId } ?: return
        if (current.foods.any { food -> food.foodId == foodId }) {
            return
        }
        val servingId = search.firstServingId(hit.id) ?: return
        stateFlow.value = current.copy(
            foods = current.foods + MealDraftFood(
                foodId = hit.id,
                name = hit.name,
                servingId = servingId,
            ),
        )
    }

    private fun save(intent: CreateMealIntent.Save) {
        val current = stateFlow.value
        val name = intent.name.trim()
        val mealType = intent.mealType.trim()
        if (name.isEmpty() || mealType.isEmpty() || current.foods.isEmpty()) {
            return
        }
        val instant = clock.now()
        meals.insert(
            mealName = name,
            mealType = mealType,
            foods = current.foods.map { food ->
                CustomMealFoodDraft(
                    foodId = food.foodId,
                    servingId = food.servingId,
                    quantity = oneServing,
                )
            },
            imageId = null,
            isScan = savedMeal,
            atEpochMillis = instant.toEpochMilliseconds(),
            date = customMealDate(instant),
        )
        stateFlow.value = current.copy(
            results = emptyList(),
            foods = emptyList(),
            savedName = name,
        )
    }
}

private const val savedMeal = 0
private const val oneServing = 1f
