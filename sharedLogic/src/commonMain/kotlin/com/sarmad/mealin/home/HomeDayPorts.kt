package com.sarmad.mealin.home

// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md
// Burned calories exclude Health Connect: docs/decisions/2026-11-27-no-store-and-health-services.md

import com.sarmad.mealin.budget.OnboardingGoal

data class LoggedDay(
    val eaten: Int,
    val breakfast: Int,
    val lunch: Int,
    val dinner: Int,
    val snacks: Int,
)

interface DayMeals {
    fun forDate(date: Int): LoggedDay
}

interface DayBudget {
    fun calorieBudget(date: Int): Int

    fun weightGoal(): OnboardingGoal?
}

interface DayBurn {
    fun calories(date: Int): Int
}

object ZeroDayBurn : DayBurn {
    override fun calories(date: Int): Int = 0
}
