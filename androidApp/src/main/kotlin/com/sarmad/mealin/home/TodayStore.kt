package com.sarmad.mealin.home

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// The screen reads this state. It does not subtract calories.

import com.sarmad.mealin.activitylog.ActivityDayBurn
import com.sarmad.mealin.foodlog.MealDetailStore
import com.sarmad.mealin.foodlog.SqlDelightMealLogRepository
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

fun todayStore(
    databases: InstalledDatabases,
    clock: Clock,
): HomeDayStore {
    return HomeDayStore(
        meals = SqlDelightDayMeals(user = databases.user),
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
        clock = clock,
    )
}

fun mealDetailStore(
    databases: InstalledDatabases,
    clock: Clock,
): MealDetailStore {
    return MealDetailStore(
        meals = SqlDelightMealLogRepository(
            catalog = databases.catalog,
            user = databases.user,
        ),
        day = SqlDelightDayMeals(user = databases.user),
        clock = clock,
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

