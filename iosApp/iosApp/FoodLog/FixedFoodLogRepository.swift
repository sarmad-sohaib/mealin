import Foundation
import SharedLogic

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Calories: docs/decisions/2026-12-05-ios-food-screen-shows-logged-calories.md
// The screen shows FoodLogState. Nothing here calls getCalculatedCalories.

final class FixedFoodSearchRepository: NSObject, FoodSearchRepository {
    func search(query: String, offset: Int32, limit: Int32) -> [FoodSearchHit] {
        guard query.lowercased().contains("banana") else {
            return []
        }
        return [fixtureFoodHit()]
    }

    func firstServingId(foodId: Int64) -> KotlinLong? {
        KotlinLong(value: 3)
    }
}

final class FixedMealLogRepository: NSObject, MealLogRepository {
    func logMeal(
        mealType: String,
        foodId: Int64,
        servingId: Int64,
        quantity: Float,
        atEpochMillis: Int64,
        date: Int32,
    ) -> LoggedFood {
        fixtureLoggedFood()
    }

    func loggedFood(foodLogId: Int64) -> LoggedFood? {
        nil
    }
}

func makeFoodLogStore(
    databases: InstalledDatabases,
    clock: KotlinClock,
) -> FoodLogStore {
    if ProcessInfo.processInfo.arguments.contains("-FoodFixture") {
        return FoodLogStore(
            search: FixedFoodSearchRepository(),
            meals: FixedMealLogRepository(),
            clock: clock,
            nameSearch: ClosedOpenFoodFactsNameSearch.shared,
            customFoods: nil,
            storedLog: nil,
            userId: 1,
            io: IosEngineKt.iosIoDispatcher(),
        )
    }
    return FoodLogStore(
        search: SqlDelightFoodSearch(database: databases.catalog),
        meals: SqlDelightMealLogRepository(catalog: databases.catalog, user: databases.user),
        clock: clock,
        nameSearch: ClosedOpenFoodFactsNameSearch.shared,
        customFoods: nil,
        storedLog: nil,
        userId: 1,
        io: IosEngineKt.iosIoDispatcher(),
    )
}

func fedFoodLogState() -> FoodLogState {
    FoodLogState(
        results: [fixtureFoodHit()],
        logged: fixtureLoggedFood(),
        shown: nil,
        remoteResults: [],
        remoteFailure: nil,
    )
}

private func fixtureFoodHit() -> FoodSearchHit {
    FoodSearchHit(id: 2, name: "Banana")
}

private func fixtureLoggedFood() -> LoggedFood {
    LoggedFood(
        mealId: 0,
        foodLogId: 0,
        foodId: 2,
        servingId: 3,
        quantity: 1,
        calories: 89,
        protein: 1.09,
        fat: 0.33,
        carbohydrates: 22.84,
    )
}
