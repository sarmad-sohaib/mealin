# 023 Home day store

Task 023. The work log is `docs/work/034-home-day-store.md`. `docs/work/031-lets-go-chunk.md` was not edited.

The store exposes eaten, burned, remaining, breakfast, lunch, dinner, snacks, and water for one day. Remaining is `calorieBudget - eaten`, then 0 when that is not positive. Burned is a separate field. `ZeroDayBurn` returns 0 and the remaining expression does not write that 0. Macro gram budgets follow `HomeViewModel.calculateNutrients`.

Decision: `docs/decisions/2026-12-05-home-day-reads-through-ports.md`.

## Committed

- `1ea6c471d4d0064b5a785c8c6c6cf4911a3b1899` Mark task 023 in progress. Regenerated `docs/BOARD.md`.
- `7630ce438c16f805a3f6729583df416643017586` Add the failing home day fixtures. No store in that commit.
- `68cab036d9f8e21646426100fc3593fd64910644` Record that the home day store reads through ports. Regenerated `docs/decisions/INDEX.md`.
- `bc046b379eef067cfa641a9acae9809d578f2f5c` Floor home remaining in the store so both apps share one number.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `7630ce438c16f805a3f6729583df416643017586`, before the store existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `HomeDayStore`, `ZeroDayBurn`, `HomeDayIntent`, `LoggedDay`, `DayMeals`, `DayBudget`, `DayBurn`, and `state` in `HomeDayStoreTest.kt`. `iosSimulatorArm64Test` did not finish because that compile failed the build. BUILD FAILED in 2m 14s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on the store sources in `bc046b379eef067cfa641a9acae9809d578f2f5c`. BUILD SUCCESSFUL in 8m 40s. `testAndroidHostTest` ran 90 tests, 0 failures: `HomeDayStoreTest` 8, `FoodSearchCatalogAndroidTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 85 tests, 0 failures: `HomeDayStoreTest` 8, `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. Budget 2000 and eaten 1500 leave 500. Eaten 2600 leaves 0 while burned stays 900. Burned 400 leaves remaining 500. `ZeroDayBurn` leaves burned 0 and remaining 500. Lose weight on budget 2000 is 175 g protein, 175 g carb, and 67 g fat. The clock instant `2026-12-05T20:00:00Z` reads the UTC day.

## Local choices

### The reads are ports in the home package

Why. `MealLogRepository` cannot total a day, and this task does not edit the foodlog package or `MealLog.sq`. The calorie budget for a date and the weight goal are not on one existing interface. `WeightGoal` is task 024. The decision records the ports.

Other ways. Add the day query to `MealLogRepository`. Read `UserDatabase` inside the store.

### Water is the consumed millilitres

Why. The day's water is `WaterRepository.consumedMillilitres` for that date. The goal is not a total for the day. The water store already exposes the goal.

Other ways. Copy `goalMillilitres` onto the home state. Also copy the water unit. The unit is a settings code, and strings stay in the apps.

### Meal totals are Int

Why. `DashboardData.caloriesConsumed` is an `Int`, and the fixtures are whole calories. The four meal totals use that same `Int`.

Other ways. Keep `MealLogSummary`'s `Float` and let the screen round to two decimals. The store would then own a display rounding this task does not name.

### The day is the clock's UTC day, and ShowDay selects another

Why. Water logs and meal rows already use `formatDateToInt` of the injected clock's UTC day. `HomeDayIntent.ShowDay` reads a different `ddMMyyyy` date. Task 023a sends a day change and does not edit `sharedLogic`.

Other ways. Show only the clock day. Pass a `TimeZone` into the store. No named decision gives the apps a zone to pass.

### ZeroDayBurn is not wired into the apps

Why. This task does not edit Android or iOS UI. `ZeroDayBurn` is the adapter the production call site passes. The remaining expression calls `DayBurn.calories` and does not write 0. Task 025 replaces that argument. Tasks 023a and 023b own the screens.

Other ways. Add a factory in the home package that passes `ZeroDayBurn`. That factory would be a second constructor, and the screens would not pass the port. Write 0 inside `remainingCalories`. The task says that 0 stays in the adapter.
