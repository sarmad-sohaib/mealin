package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// The screen shows logged.calories. This store does not calculate them.

import com.sarmad.mealin.customfood.CustomFood
import com.sarmad.mealin.customfood.CustomFoodRepository
import com.sarmad.mealin.foodlog.FoodSearchRepository
import com.sarmad.mealin.foodlog.LoggedFood
import com.sarmad.mealin.foodlog.MealLogRepository
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.seam.firstCustomFoodId
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

const val openFoodFactsBaseUrl = "https://world.openfoodfacts.org"

data class BarcodeState(
    val name: String = "",
    val foodId: Long = 0,
    val servingId: Long = 0,
    val failure: BarcodeFailure? = null,
    val logged: LoggedFood? = null,
)

sealed interface BarcodeIntent {
    data object Scan : BarcodeIntent

    data class Log(
        val mealType: String,
    ) : BarcodeIntent
}

fun barcodeFoodIdStart(existingIds: List<Long>): Long {
    val highest = existingIds.maxOrNull() ?: (firstCustomFoodId - 1L)
    return maxOf(highest + 1L, firstCustomFoodId)
}

fun barcodeFoodIdStart(foods: CustomFoodRepository): Long {
    return barcodeFoodIdStart(existingIds = foods.allFoods().map { food -> food.id })
}

class BarcodeStore(
    private val scanner: BarcodeScanner,
    private val resolver: BarcodeResolver,
    private val search: FoodSearchRepository,
    private val foods: CustomFoodRepository,
    private val meals: MealLogRepository,
    private val storedLog: StoredFoodLog,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(BarcodeState())
    val state: StateFlow<BarcodeState> = stateFlow.asStateFlow()
    private var openedCatalog = false
    private var storedCalories: Float? = null
    private var storedProtein: Float? = null
    private var storedFat: Float? = null
    private var storedCarbs: Float? = null

    suspend fun apply(intent: BarcodeIntent) {
        when (intent) {
            BarcodeIntent.Scan -> scan()
            is BarcodeIntent.Log -> log(mealType = intent.mealType)
        }
    }

    private suspend fun scan() {
        val code = scanner.scan().trim()
        if (code.isEmpty()) {
            return
        }
        when (val result = resolver.resolve(code)) {
            is BarcodeResolution.CatalogHit -> openCatalog(hit = result)
            is BarcodeResolution.Stored -> openStored(food = result.food)
            is BarcodeResolution.Failed -> fail(code = result.code)
        }
    }

    private fun openCatalog(hit: BarcodeResolution.CatalogHit) {
        val servingId = search.firstServingId(hit.id) ?: return
        openedCatalog = true
        clearStoredMacros()
        stateFlow.value = BarcodeState(
            name = hit.name,
            foodId = hit.id,
            servingId = servingId,
        )
    }

    private fun openStored(food: CustomFood) {
        val serving = foods.servings(food.id).firstOrNull() ?: return
        openedCatalog = false
        storedCalories = food.calories
        storedProtein = food.protein
        storedFat = food.fat
        storedCarbs = food.carbs
        stateFlow.value = BarcodeState(
            name = food.name,
            foodId = food.id,
            servingId = serving.id,
        )
    }

    private fun fail(code: BarcodeFailure) {
        openedCatalog = false
        clearStoredMacros()
        stateFlow.value = BarcodeState(failure = code)
    }

    private fun log(mealType: String) {
        val type = mealType.trim()
        if (type.isEmpty()) {
            return
        }
        val current = stateFlow.value
        if (current.foodId == 0L || current.servingId == 0L || current.name.isEmpty()) {
            return
        }
        val instant = clock.now()
        val logged = if (openedCatalog) {
            meals.logMeal(
                mealType = type,
                foodId = current.foodId,
                servingId = current.servingId,
                quantity = 1f,
                atEpochMillis = instant.toEpochMilliseconds(),
                date = barcodeDate(instant),
            )
        } else {
            storedLog.log(
                mealType = type,
                foodId = current.foodId,
                servingId = current.servingId,
                quantity = 1f,
                calories = storedCalories ?: return,
                protein = storedProtein ?: return,
                fat = storedFat ?: return,
                carbohydrates = storedCarbs ?: return,
                atEpochMillis = instant.toEpochMilliseconds(),
                date = barcodeDate(instant),
            )
        }
        stateFlow.value = current.copy(logged = logged)
    }

    private fun clearStoredMacros() {
        storedCalories = null
        storedProtein = null
        storedFat = null
        storedCarbs = null
    }
}

private fun barcodeDate(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
