package com.sarmad.mealin.home

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Clock: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
// Day: docs/decisions/2026-11-30-water-log-date-is-utc.md
// Burned calories exclude Health Connect: docs/decisions/2026-11-27-no-store-and-health-services.md

import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.water.WaterRepository
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

data class HomeDayState(
    val date: Int,
    val eaten: Int,
    val burned: Int,
    val remaining: Int,
    val breakfast: Int,
    val lunch: Int,
    val dinner: Int,
    val snacks: Int,
    val waterMillilitres: Int,
    val proteinBudgetGrams: Int,
    val carbBudgetGrams: Int,
    val fatBudgetGrams: Int,
)

sealed interface HomeDayIntent {
    data class ShowDay(
        val date: Int,
    ) : HomeDayIntent
}

class HomeDayStore(
    private val meals: DayMeals,
    private val water: WaterRepository,
    private val budget: DayBudget,
    private val burn: DayBurn,
    private val clock: Clock,
) {
    private val stateFlow = MutableStateFlow(read(homeDay(clock.now())))
    val state: StateFlow<HomeDayState> = stateFlow.asStateFlow()

    suspend fun apply(intent: HomeDayIntent) {
        when (intent) {
            is HomeDayIntent.ShowDay -> {
                stateFlow.value = read(intent.date)
            }
        }
    }

    private fun read(date: Int): HomeDayState {
        val food = meals.forDate(date)
        val calorieBudget = budget.calorieBudget(date)
        val goal = budget.weightGoal()
        return HomeDayState(
            date = date,
            eaten = food.eaten,
            burned = burn.calories(date),
            remaining = remainingCalories(
                calorieBudget = calorieBudget,
                eaten = food.eaten,
            ),
            breakfast = food.breakfast,
            lunch = food.lunch,
            dinner = food.dinner,
            snacks = food.snacks,
            waterMillilitres = water.consumedMillilitres(date),
            proteinBudgetGrams = macroGrams(
                share = proteinShare(goal),
                calorieBudget = calorieBudget,
                divisor = proteinAndCarbDivisor,
            ),
            carbBudgetGrams = macroGrams(
                share = carbShare(goal),
                calorieBudget = calorieBudget,
                divisor = proteinAndCarbDivisor,
            ),
            fatBudgetGrams = macroGrams(
                share = fatShare,
                calorieBudget = calorieBudget,
                divisor = fatDivisor,
            ),
        )
    }
}

// DashboardData.caloriesLeft is calorieBudget - caloriesConsumed.
// HomeFragment.setCaloriesLeft shows that number when it is positive, otherwise 0.
// Burned calories are not a term. ZeroDayBurn's 0 is not written here.
private fun remainingCalories(
    calorieBudget: Int,
    eaten: Int,
): Int {
    return (calorieBudget - eaten).coerceAtLeast(0)
}

// HomeViewModel.calculateNutrients.
private fun proteinShare(goal: OnboardingGoal?): Double {
    return when (goal) {
        OnboardingGoal.LooseWeight -> loseProteinShare
        OnboardingGoal.MaintainWeight -> maintainProteinShare
        OnboardingGoal.GainWeight, null -> otherProteinShare
    }
}

private fun carbShare(goal: OnboardingGoal?): Double {
    return when (goal) {
        OnboardingGoal.LooseWeight -> loseCarbShare
        OnboardingGoal.MaintainWeight -> maintainCarbShare
        OnboardingGoal.GainWeight, null -> otherCarbShare
    }
}

private fun macroGrams(
    share: Double,
    calorieBudget: Int,
    divisor: Int,
): Int {
    return ((share * calorieBudget) / divisor).roundToInt()
}

private fun homeDay(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}

private const val loseProteinShare = 0.35
private const val maintainProteinShare = 0.2
private const val otherProteinShare = 0.3
private const val loseCarbShare = 0.35
private const val maintainCarbShare = 0.5
private const val otherCarbShare = 0.4
private const val fatShare = 0.3
private const val proteinAndCarbDivisor = 4
private const val fatDivisor = 9
