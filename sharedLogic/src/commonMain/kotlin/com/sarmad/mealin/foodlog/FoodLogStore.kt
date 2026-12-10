package com.sarmad.mealin.foodlog

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Meal date: docs/decisions/2026-12-02-food-search-and-meal-rows.md

import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

data class ShownFood(
    val id: Long,
    val name: String,
    val servingId: Long,
)

data class FoodLogState(
    val results: List<FoodSearchHit> = emptyList(),
    val logged: LoggedFood? = null,
    val shown: ShownFood? = null,
)

sealed interface FoodLogIntent {
    data class Search(
        val query: String,
        val offset: Int,
        val limit: Int,
    ) : FoodLogIntent

    data class ShowFood(
        val foodId: Long,
    ) : FoodLogIntent

    data class LogMeal(
        val mealType: String,
        val foodId: Long,
        val servingId: Long,
        val quantity: Float,
    ) : FoodLogIntent
}

class FoodLogStore(
    private val search: FoodSearchRepository,
    private val meals: MealLogRepository,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(FoodLogState())
    val state: StateFlow<FoodLogState> = stateFlow.asStateFlow()

    suspend fun apply(intent: FoodLogIntent) {
        when (intent) {
            is FoodLogIntent.Search -> showSearch(intent)
            is FoodLogIntent.ShowFood -> showFood(intent)
            is FoodLogIntent.LogMeal -> logMeal(intent)
        }
    }

    private fun showSearch(intent: FoodLogIntent.Search) {
        stateFlow.value = stateFlow.value.copy(
            results = search.search(
                query = intent.query,
                offset = intent.offset,
                limit = intent.limit,
            ),
            shown = null,
        )
    }

    private fun showFood(intent: FoodLogIntent.ShowFood) {
        val hit = stateFlow.value.results.firstOrNull { result ->
            result.id == intent.foodId
        } ?: return
        val servingId = search.firstServingId(hit.id) ?: return
        stateFlow.value = stateFlow.value.copy(
            shown = ShownFood(
                id = hit.id,
                name = hit.name,
                servingId = servingId,
            ),
        )
    }

    private fun logMeal(intent: FoodLogIntent.LogMeal) {
        val instant = clock.now()
        val logged = meals.logMeal(
            mealType = intent.mealType,
            foodId = intent.foodId,
            servingId = intent.servingId,
            quantity = intent.quantity,
            atEpochMillis = instant.toEpochMilliseconds(),
            date = mealLogDate(instant),
        )
        stateFlow.value = stateFlow.value.copy(logged = logged)
    }
}

private fun mealLogDate(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
