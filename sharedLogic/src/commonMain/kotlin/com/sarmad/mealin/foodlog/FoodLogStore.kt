package com.sarmad.mealin.foodlog

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Meal date: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// Search dispatcher: docs/decisions/2026-12-23-catalog-search-pages-the-match.md

import com.sarmad.mealin.barcode.StoredFoodLog
import com.sarmad.mealin.customfood.CustomFood
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.seam.firstCustomFoodId
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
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
    val remoteResults: List<RemoteFoodHit> = emptyList(),
    val remoteFailure: NameSearchFailure? = null,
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

    data class SearchOpenFoodFacts(
        val query: String,
    ) : FoodLogIntent

    data class PickRemote(
        val code: String,
    ) : FoodLogIntent
}

class FoodLogStore(
    private val search: FoodSearchRepository,
    private val meals: MealLogRepository,
    private val clock: Clock,
    private val nameSearch: OpenFoodFactsNameSearch = ClosedOpenFoodFactsNameSearch,
    private val customFoods: CustomFoodStore? = null,
    private val storedLog: StoredFoodLog? = null,
    private val userId: Long = 1L,
    private val io: CoroutineDispatcher = Dispatchers.Unconfined,
) {
    private val stateFlow = MutableStateFlow(FoodLogState())
    val state: StateFlow<FoodLogState> = stateFlow.asStateFlow()
    private var remoteProducts: List<RemoteFoodProduct> = emptyList()
    private var storedFood: CustomFood? = null

    suspend fun apply(intent: FoodLogIntent) {
        when (intent) {
            is FoodLogIntent.Search -> showSearch(intent)
            is FoodLogIntent.ShowFood -> showFood(intent)
            is FoodLogIntent.LogMeal -> logMeal(intent)
            is FoodLogIntent.SearchOpenFoodFacts -> searchRemote(intent)
            is FoodLogIntent.PickRemote -> pickRemote(intent)
        }
    }

    private suspend fun showSearch(intent: FoodLogIntent.Search) {
        storedFood = null
        val results = withContext(io) {
            search.search(
                query = intent.query,
                offset = intent.offset,
                limit = intent.limit,
            )
        }
        stateFlow.value = stateFlow.value.copy(
            results = results,
            shown = null,
        )
    }

    private fun showFood(intent: FoodLogIntent.ShowFood) {
        val hit = stateFlow.value.results.firstOrNull { result ->
            result.id == intent.foodId
        } ?: return
        val servingId = search.firstServingId(hit.id) ?: return
        storedFood = null
        stateFlow.value = stateFlow.value.copy(
            shown = ShownFood(
                id = hit.id,
                name = hit.name,
                servingId = servingId,
            ),
        )
    }

    private suspend fun searchRemote(intent: FoodLogIntent.SearchOpenFoodFacts) {
        val query = intent.query.trim()
        if (query.isEmpty()) {
            return
        }
        when (val result = nameSearch.search(query)) {
            is NameSearchResult.Hits -> {
                remoteProducts = result.products
                stateFlow.value = stateFlow.value.copy(
                    remoteResults = result.products.map { product -> product.hit() },
                    remoteFailure = null,
                )
            }
            is NameSearchResult.Failed -> {
                remoteProducts = emptyList()
                stateFlow.value = stateFlow.value.copy(
                    remoteResults = emptyList(),
                    remoteFailure = result.code,
                )
            }
        }
    }

    private fun pickRemote(intent: FoodLogIntent.PickRemote) {
        val foods = customFoods ?: return
        val product = remoteProducts.firstOrNull { remote ->
            remote.code == intent.code
        } ?: return
        val created = storeRemoteProduct(
            foods = foods,
            userId = userId,
            product = product,
        )
        val serving = foods.servings(created.id).firstOrNull() ?: return
        storedFood = created
        stateFlow.value = stateFlow.value.copy(
            shown = ShownFood(
                id = created.id,
                name = created.name,
                servingId = serving.id,
            ),
        )
    }

    private fun logMeal(intent: FoodLogIntent.LogMeal) {
        val instant = clock.now()
        val stored = storedFood
        val logged = if (stored != null && stored.id == intent.foodId) {
            val writer = storedLog ?: return
            writer.log(
                mealType = intent.mealType,
                foodId = stored.id,
                servingId = intent.servingId,
                quantity = intent.quantity,
                calories = stored.calories,
                protein = stored.protein,
                fat = stored.fat,
                carbohydrates = stored.carbs,
                atEpochMillis = instant.toEpochMilliseconds(),
                date = mealLogDate(instant),
            )
        } else if (intent.foodId >= firstCustomFoodId) {
            return
        } else {
            meals.logMeal(
                mealType = intent.mealType,
                foodId = intent.foodId,
                servingId = intent.servingId,
                quantity = intent.quantity,
                atEpochMillis = instant.toEpochMilliseconds(),
                date = mealLogDate(instant),
            )
        }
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
