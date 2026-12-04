# 035 Weight and weigh-in

Task 024. The work log is `docs/work/035-weight-and-weigh-in.md`. `docs/work/031-lets-go-chunk.md` was not edited.

The store weighs in with the injected clock. Updating the current weight fails when no log has a timestamp, fails when the write count is 0, and succeeds when the write count is positive. The goal id on the log is the id the caller passed. Completing a goal sets that goal completed. Switching to maintain inserts an incomplete `MaintainWeight` goal and copies `UserPreference.calorieBudget`. BMI is `calculateBMIFromCmAndLbs` of the stored centimetres and pounds. `GetWeightChangeWithTimeUseCase` has no members.

Decision: `docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md`.

## Committed

- `e29ec583ff2db4870d5574493a392eafa77acaa5` Mark task 024 in progress. Regenerated `docs/BOARD.md`.
- `f8891212d8e325ec28ad470aead4d59cecae487a` Record the weight schema before the migration. Regenerated `docs/decisions/INDEX.md`.
- `be6e62e59dc8eab63bc42c03f4009d8e1631bfe8` Add the failing weigh-in outcomes. No store or weight migration in that commit.
- `870410758cd96cb0a4e455fd6be872197ad87ec7` Let this task own `CatalogSchemaTest`. The weight migration changes the schema version that test asserts.
- `ae0f8ac45f5274ec49f769b4724405e004581834` Lock a same-day weigh-in to the earlier log. Still no store or migration.
- `1f570e8ea7e858171843d51bff64a6c8cb687456` Store a weigh-in with the injected clock. Migration `3.sqm` creates `WeightLog` and `WeightGoal`.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `be6e62e59dc8eab63bc42c03f4009d8e1631bfe8`, before the store and the weight migration existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `WeightStore`, `WeightIntent`, `WeighInResult`, `SqlDelightWeightRepository`, `WeightRepository`, `WeightGoal`, and `weightLogQueries` in `WeighInTest.kt`. `iosSimulatorArm64Test` did not finish because that compile failed first. BUILD FAILED in 3m 56s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `1f570e8ea7e858171843d51bff64a6c8cb687456`. BUILD SUCCESSFUL in 1m 23s. `testAndroidHostTest` ran 95 tests, 0 failures: `WeighInTest` 13, `FoodSearchCatalogAndroidTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 90 tests, 0 failures: `WeighInTest` 13, `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. A same-day weigh-in at `2026-11-30T15:00:00Z` updates the log written at `2026-11-30T00:00:00Z` and keeps the caller goal id. BMI for 175 cm and 154 lb is `(175 to 154).calculateBMIFromCmAndLbs()`. The maintain goal stores calorie budget 1800 from `UserPreference`, not 1000 from the previous goal.

## Local choices

### No index on `weightGoalId`

Why. The tests read the latest row. The legacy index is on `weightGoalId`. Nothing in this task reads a large set of logs for one goal.

Other ways. Copy that index. Add an index on `updatedAt` for the day match. The tests still pass without either.

### The day query casts the clock to `INTEGER`

Why. `date(:atEpochMillis / 1000, 'unixepoch')` made SQLDelight bind a string. `CAST(:atEpochMillis AS INTEGER)` binds a long. The comparison is still `date` of the unix epoch, which is the UTC day.

Other ways. Compare the values as day numbers with division by 86400000. That drops `date()`. Match the `date` column instead of `updatedAt`. The legacy update matches `updatedAt`.
