package com.sarmad.mealin.foodlog

// Detail: docs/decisions/2026-12-10-meal-detail-reads-the-stored-foods.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// The lines are the stored foods. This file does not read the catalog.

import com.sarmad.mealin.home.DayMeals
import com.sarmad.mealin.home.LoggedDay
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StoredMealFood(
    val foodLogId: Long,
    val name: String,
    val quantity: Float,
    val calories: Float,
)

data class MealFoodLine(
    val foodLogId: Long,
    val name: String,
    val quantityText: String,
    val calories: Float,
)

data class MealDetailState(
    val mealType: String = "",
    val date: Int = 0,
    val foods: List<MealFoodLine> = emptyList(),
    val calories: Int = 0,
)

sealed interface MealDetailIntent {
    data class Show(
        val mealType: String,
        val date: Int,
    ) : MealDetailIntent

    data class Increase(
        val foodLogId: Long,
    ) : MealDetailIntent

    data class Decrease(
        val foodLogId: Long,
    ) : MealDetailIntent

    data class Remove(
        val foodLogId: Long,
    ) : MealDetailIntent
}

interface MealDetailRepository {
    fun foods(
        mealType: String,
        date: Int,
    ): List<StoredMealFood>

    fun increase(
        foodLogId: Long,
        atEpochMillis: Long,
    )

    fun decrease(
        foodLogId: Long,
        atEpochMillis: Long,
    )

    fun remove(
        foodLogId: Long,
        atEpochMillis: Long,
    )
}

class MealDetailStore(
    private val meals: MealDetailRepository,
    private val day: DayMeals,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(MealDetailState())
    val state: StateFlow<MealDetailState> = stateFlow.asStateFlow()

    suspend fun apply(intent: MealDetailIntent) {
        when (intent) {
            is MealDetailIntent.Show -> show(
                mealType = intent.mealType,
                date = intent.date,
            )
            is MealDetailIntent.Increase -> {
                meals.increase(
                    foodLogId = intent.foodLogId,
                    atEpochMillis = clock.now().toEpochMilliseconds(),
                )
                show(
                    mealType = stateFlow.value.mealType,
                    date = stateFlow.value.date,
                )
            }
            is MealDetailIntent.Decrease -> {
                meals.decrease(
                    foodLogId = intent.foodLogId,
                    atEpochMillis = clock.now().toEpochMilliseconds(),
                )
                show(
                    mealType = stateFlow.value.mealType,
                    date = stateFlow.value.date,
                )
            }
            is MealDetailIntent.Remove -> {
                meals.remove(
                    foodLogId = intent.foodLogId,
                    atEpochMillis = clock.now().toEpochMilliseconds(),
                )
                show(
                    mealType = stateFlow.value.mealType,
                    date = stateFlow.value.date,
                )
            }
        }
    }

    private fun show(
        mealType: String,
        date: Int,
    ) {
        val type = mealType.lowercase()
        stateFlow.value = MealDetailState(
            mealType = type,
            date = date,
            foods = meals.foods(
                mealType = type,
                date = date,
            ).map { food ->
                MealFoodLine(
                    foodLogId = food.foodLogId,
                    name = food.name,
                    quantityText = quantityText(food.quantity),
                    calories = food.calories,
                )
            },
            calories = mealCalories(
                day = day.forDate(date),
                mealType = type,
            ),
        )
    }
}

private fun mealCalories(
    day: LoggedDay,
    mealType: String,
): Int {
    return when (mealType) {
        "lunch" -> day.lunch
        "dinner" -> day.dinner
        "snack", "snacks" -> day.snacks
        else -> day.breakfast
    }
}

private fun quantityText(quantity: Float): String {
    val whole = quantity.roundToInt()
    return if (quantity == whole.toFloat()) {
        whole.toString()
    } else {
        quantity.toString()
    }
}
