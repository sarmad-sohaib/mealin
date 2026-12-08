package com.sarmad.mealin.home

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// The screen reads this state. It does not subtract calories.

import com.sarmad.mealin.activitylog.ActivityDayBurn
import com.sarmad.mealin.activitylog.SqlDelightActivityLogRepository
import com.sarmad.mealin.budget.OnboardingGoal
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.onboarding.OnboardingRepository
import com.sarmad.mealin.onboarding.SqlDelightOnboardingRepository
import com.sarmad.mealin.water.SqlDelightWaterRepository
import com.sarmad.mealin.weight.SqlDelightWeightRepository
import kotlin.time.Clock

data class TodayWeight(
    val currentLb: Int,
    val targetLb: Int,
)

fun todayStore(databases: InstalledDatabases): HomeDayStore {
    return HomeDayStore(
        meals = NoMealRows(),
        water = SqlDelightWaterRepository(
            database = databases.water,
            userDatabase = databases.user,
        ),
        budget = ProfileDayBudget(
            repository = SqlDelightOnboardingRepository(database = databases.user),
        ),
        burn = ActivityDayBurn(
            logs = SqlDelightActivityLogRepository(
                catalog = databases.catalog,
                user = databases.user,
            ),
        ),
        clock = Clock.System,
    )
}

fun todayWeight(user: UserDatabase): TodayWeight {
    val weights = SqlDelightWeightRepository(database = user)
    return TodayWeight(
        currentLb = weights.currentWeightLb() ?: 0,
        targetLb = weights.latestGoal()?.targetWeightLb ?: 0,
    )
}

class ProfileDayBudget(
    private val repository: OnboardingRepository,
) : DayBudget {
    override fun calorieBudget(date: Int): Int {
        return repository.profile()?.calorieBudget ?: 0
    }

    override fun weightGoal(): OnboardingGoal? = null
}

// MealLog.sq has no day total. A logged meal arrives in task 040.
private class NoMealRows : DayMeals {
    override fun forDate(date: Int): LoggedDay {
        return LoggedDay(
            eaten = 0,
            breakfast = 0,
            lunch = 0,
            dinner = 0,
            snacks = 0,
        )
    }
}
