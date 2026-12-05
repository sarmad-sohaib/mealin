import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Ports: docs/decisions/2026-12-05-home-day-reads-through-ports.md
// Collect: docs/decisions/2026-11-28-skie-collects-the-store.md
// The screen shows HomeDayState. Nothing here subtracts calories.
// DayMeals and DayBudget have no app constructor. These adapters return 0.
// Burn is the existing ZeroDayBurn. No production host is named.

func makeHomeStore() -> HomeDayStore {
    HomeDayStore(
        meals: FixedDayMeals(),
        water: FixedWaterRepository(rows: [], consumed: 0, goal: 0),
        budget: FixedDayBudget(),
        burn: ZeroDayBurn.shared,
        clock: SystemClockKt.systemClock(),
    )
}

func fedHomeState() -> HomeDayState {
    HomeDayState(
        date: 0,
        eaten: 100,
        burned: 40,
        remaining: 0,
        breakfast: 0,
        lunch: 0,
        dinner: 0,
        snacks: 0,
        waterMillilitres: 0,
        proteinBudgetGrams: 0,
        carbBudgetGrams: 0,
        fatBudgetGrams: 0,
    )
}

final class FixedDayMeals: NSObject, DayMeals {
    func forDate(date: Int32) -> LoggedDay {
        LoggedDay(
            eaten: 0,
            breakfast: 0,
            lunch: 0,
            dinner: 0,
            snacks: 0,
        )
    }
}

final class FixedDayBudget: NSObject, DayBudget {
    func calorieBudget(date: Int32) -> Int32 {
        0
    }

    func weightGoal() -> OnboardingGoal? {
        nil
    }
}
