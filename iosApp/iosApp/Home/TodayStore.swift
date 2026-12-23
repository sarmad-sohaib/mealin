import Foundation
import SharedLogic

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// The screen reads this state. It does not subtract calories.
// Meal calories are the stored MealLog totals.

struct TodayWeight {
    var currentLb: Int32
    var targetLb: Int32
}

func makeTodayStore(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> HomeDayStore {
    HomeDayStore(
        meals: SqlDelightDayMeals(user: databases.user),
        water: SqlDelightWaterRepository(
            database: databases.water,
            userDatabase: databases.user,
        ),
        budget: ProfileDayBudget(
            repository: SqlDelightOnboardingRepository(database: databases.user),
        ),
        burn: ActivityDayBurn(
            logs: SqlDelightActivityLogRepository(
                catalog: databases.catalog,
                user: databases.user,
            ),
        ),
        clock: clock,
    )
}

func makeMealDetailStore(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> MealDetailStore {
    MealDetailStore(
        meals: SqlDelightMealLogRepository(catalog: databases.catalog, user: databases.user),
        day: SqlDelightDayMeals(user: databases.user),
        clock: clock,
    )
}

func readTodayWeight(user: UserDatabase) -> TodayWeight {
    let weights = SqlDelightWeightRepository(database: user)
    let current = weights.currentWeightLb()?.int32Value ?? 0
    let target = weights.latestGoal()?.targetWeightLb ?? 0
    return TodayWeight(currentLb: current, targetLb: target)
}

final class ProfileDayBudget: NSObject, DayBudget {
    private let repository: OnboardingRepository

    init(repository: OnboardingRepository) {
        self.repository = repository
    }

    func calorieBudget(date: Int32) -> Int32 {
        repository.profile()?.calorieBudget ?? 0
    }

    func weightGoal() -> OnboardingGoal? {
        nil
    }
}
