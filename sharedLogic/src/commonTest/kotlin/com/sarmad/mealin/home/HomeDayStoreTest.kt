package com.sarmad.mealin.home

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Remaining: DashboardData.caloriesLeft, floored for the UI in the store.
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md

import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.water.WaterContainer
import com.sarmad.mealin.water.WaterRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class HomeDayStoreTest {

    @Test
    fun remainingIs500WhenBudgetIs2000AndEatenIs1500() = runTest {
        val store = store(
            food = loggedDay(
                eaten = 1500,
                breakfast = 200,
                lunch = 300,
                dinner = 400,
                snacks = 600,
            ),
            budget = 2000,
            goal = OnboardingGoal.LooseWeight,
            burned = 0,
            waterMillilitres = 750,
        )

        assertEquals(clockDay, store.state.value.date)
        assertEquals(1500, store.state.value.eaten)
        assertEquals(500, store.state.value.remaining)
        assertEquals(200, store.state.value.breakfast)
        assertEquals(300, store.state.value.lunch)
        assertEquals(400, store.state.value.dinner)
        assertEquals(600, store.state.value.snacks)
        assertEquals(750, store.state.value.waterMillilitres)
    }

    @Test
    fun remainingIs0WhenEatenExceedsTheBudget() = runTest {
        val store = store(
            food = loggedDay(eaten = 2600),
            budget = 2000,
            goal = OnboardingGoal.LooseWeight,
            burned = 900,
            waterMillilitres = 0,
        )

        assertEquals(2600, store.state.value.eaten)
        assertEquals(900, store.state.value.burned)
        assertEquals(0, store.state.value.remaining)
    }

    @Test
    fun burnedStaysASeparateField() = runTest {
        val store = store(
            food = loggedDay(eaten = 1500),
            budget = 2000,
            goal = OnboardingGoal.MaintainWeight,
            burned = 400,
            waterMillilitres = 0,
        )

        assertEquals(400, store.state.value.burned)
        assertEquals(500, store.state.value.remaining)
    }

    @Test
    fun zeroDayBurnIs0AndRemainingIgnoresIt() = runTest {
        val store = HomeDayStore(
            meals = FakeDayMeals(loggedDay(eaten = 1500)),
            water = FakeWaterRepository(consumed = 0),
            budget = FakeDayBudget(
                calorieBudget = 2000,
                goal = OnboardingGoal.LooseWeight,
            ),
            burn = ZeroDayBurn,
            clock = clock,
        )

        assertEquals(0, store.state.value.burned)
        assertEquals(500, store.state.value.remaining)
    }

    @Test
    fun loseWeightMacroBudgetsFollowTheLegacyShares() = runTest {
        val store = store(
            food = loggedDay(eaten = 1500),
            budget = 2000,
            goal = OnboardingGoal.LooseWeight,
            burned = 400,
            waterMillilitres = 0,
        )

        assertEquals(175, store.state.value.proteinBudgetGrams)
        assertEquals(175, store.state.value.carbBudgetGrams)
        assertEquals(67, store.state.value.fatBudgetGrams)
        assertEquals(500, store.state.value.remaining)
    }

    @Test
    fun maintainWeightMacroBudgetsFollowTheLegacyShares() = runTest {
        val store = store(
            food = loggedDay(eaten = 0),
            budget = 2000,
            goal = OnboardingGoal.MaintainWeight,
            burned = 0,
            waterMillilitres = 0,
        )

        assertEquals(100, store.state.value.proteinBudgetGrams)
        assertEquals(250, store.state.value.carbBudgetGrams)
        assertEquals(67, store.state.value.fatBudgetGrams)
    }

    @Test
    fun otherGoalsUseTheElseMacroShares() = runTest {
        val gain = store(
            food = loggedDay(eaten = 0),
            budget = 2000,
            goal = OnboardingGoal.GainWeight,
            burned = 0,
            waterMillilitres = 0,
        )
        val missing = store(
            food = loggedDay(eaten = 0),
            budget = 2000,
            goal = null,
            burned = 0,
            waterMillilitres = 0,
        )

        assertEquals(150, gain.state.value.proteinBudgetGrams)
        assertEquals(200, gain.state.value.carbBudgetGrams)
        assertEquals(67, gain.state.value.fatBudgetGrams)
        assertEquals(150, missing.state.value.proteinBudgetGrams)
        assertEquals(200, missing.state.value.carbBudgetGrams)
        assertEquals(67, missing.state.value.fatBudgetGrams)
    }

    @Test
    fun showDayReadsThatDay() = runTest {
        val nextDay = formatDateToInt(day = 6, month = 12, year = 2026)
        val meals = FakeDayMeals(
            today = loggedDay(eaten = 1500),
            otherDate = nextDay,
            other = loggedDay(eaten = 2600),
        )
        val budget = FakeDayBudget(
            calorieBudget = 2000,
            goal = OnboardingGoal.LooseWeight,
            otherDate = nextDay,
            otherBudget = 2000,
        )
        val store = HomeDayStore(
            meals = meals,
            water = FakeWaterRepository(consumed = 100, otherDate = nextDay, otherConsumed = 50),
            budget = budget,
            burn = FakeDayBurn(calories = 10, otherDate = nextDay, otherCalories = 80),
            clock = clock,
        )

        assertEquals(500, store.state.value.remaining)
        assertEquals(10, store.state.value.burned)
        assertEquals(100, store.state.value.waterMillilitres)

        store.apply(HomeDayIntent.ShowDay(date = nextDay))

        assertEquals(nextDay, store.state.value.date)
        assertEquals(2600, store.state.value.eaten)
        assertEquals(0, store.state.value.remaining)
        assertEquals(80, store.state.value.burned)
        assertEquals(50, store.state.value.waterMillilitres)
    }
}

private val clockDay = formatDateToInt(day = 5, month = 12, year = 2026)

private val clock = FixedClock(Instant.parse("2026-12-05T20:00:00Z"))

private fun store(
    food: LoggedDay,
    budget: Int,
    goal: OnboardingGoal?,
    burned: Int,
    waterMillilitres: Int,
): HomeDayStore {
    return HomeDayStore(
        meals = FakeDayMeals(food),
        water = FakeWaterRepository(consumed = waterMillilitres),
        budget = FakeDayBudget(
            calorieBudget = budget,
            goal = goal,
        ),
        burn = FakeDayBurn(calories = burned),
        clock = clock,
    )
}

private fun loggedDay(
    eaten: Int,
    breakfast: Int = 0,
    lunch: Int = 0,
    dinner: Int = 0,
    snacks: Int = 0,
): LoggedDay {
    return LoggedDay(
        eaten = eaten,
        breakfast = breakfast,
        lunch = lunch,
        dinner = dinner,
        snacks = snacks,
    )
}

private class FakeDayMeals(
    private val today: LoggedDay,
    private val otherDate: Int? = null,
    private val other: LoggedDay? = null,
) : DayMeals {
    override fun forDate(date: Int): LoggedDay {
        if (date == otherDate && other != null) {
            return other
        }
        if (date == clockDay) {
            return today
        }
        return LoggedDay(
            eaten = 0,
            breakfast = 0,
            lunch = 0,
            dinner = 0,
            snacks = 0,
        )
    }
}

private class FakeDayBudget(
    private val calorieBudget: Int,
    private val goal: OnboardingGoal?,
    private val otherDate: Int? = null,
    private val otherBudget: Int? = null,
) : DayBudget {
    override fun calorieBudget(date: Int): Int {
        if (date == otherDate && otherBudget != null) {
            return otherBudget
        }
        if (date == clockDay) {
            return calorieBudget
        }
        return 0
    }

    override fun weightGoal(): OnboardingGoal? = goal
}

private class FakeDayBurn(
    private val calories: Int,
    private val otherDate: Int? = null,
    private val otherCalories: Int? = null,
) : DayBurn {
    override fun calories(date: Int): Int {
        if (date == otherDate && otherCalories != null) {
            return otherCalories
        }
        if (date == clockDay) {
            return calories
        }
        return 0
    }
}

private class FakeWaterRepository(
    private val consumed: Int,
    private val otherDate: Int? = null,
    private val otherConsumed: Int? = null,
) : WaterRepository {
    override fun containers(): List<WaterContainer> = emptyList()

    override fun consumedMillilitres(date: Int): Int {
        if (date == otherDate && otherConsumed != null) {
            return otherConsumed
        }
        if (date == clockDay) {
            return consumed
        }
        return 0
    }

    override fun logWater(
        containerId: Long,
        date: Int,
        atEpochMillis: Long,
    ) = Unit

    override fun goalMillilitres(): Int = 0
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
