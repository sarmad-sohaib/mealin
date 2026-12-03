# 030 Food search and meal log

Task 020. The work log is `docs/work/030-food-search-and-meal-log.md`. `docs/work/027-lets-go-chunk.md` was not edited.

Search is offline. `banana` on the three-food fixture returns food ids 3, 2, 4. Logging food 2 at serving 3 and quantity 2 writes the task 010 macros, and those calories stay after the fixture catalog calories change to 10. The real catalog search for `banana`, limited to 1000 rows, includes food id 2.

Decision: `docs/decisions/2026-12-02-food-search-and-meal-rows.md`.

## Committed

- `9c9882455d64a273aa5f5d6c63e1658088e28533` Mark task 020 in progress. Regenerated `docs/BOARD.md`. The Owns list names the catalog `Search.sq`, the meal migration, `CatalogSchemaTest`, and the host and simulator tests that open the repo catalog.
- `b2da69c0757bf19ac0ce14acef78f7df20c5ba08` Record where search and meal rows live. Regenerated `docs/decisions/INDEX.md`.
- `7964cd113ef791b76003100e555fb13f5faa1ca4` Add the failing food search and meal snapshot tests. No production search or meal log in that commit.
- `dd8cc0168fd54dcdbef1c161e30fc94f30d88a37` Search foods offline and keep the logged macros.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `7964cd113ef791b76003100e555fb13f5faa1ca4`, before the search file and the meal migration existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `SqlDelightMealLogRepository`, `FoodLogStore`, `SqlDelightFoodSearch`, `FoodLogIntent`, and `LoggedFood` in `MealLogSnapshotTest.kt` and `SearchRankingTest.kt`. `iosSimulatorArm64Test` did not finish because that compile failed first. BUILD FAILED in 3m 15s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `dd8cc0168fd54dcdbef1c161e30fc94f30d88a37`. BUILD SUCCESSFUL in 4m 28s. `testAndroidHostTest` ran 82 tests, 0 failures: `FoodSearchCatalogAndroidTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 77 tests, 0 failures: `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. `banana` on the fixture is ids 3, 2, 4. The logged calories stay at the value computed from 89 kcal after the fixture food is updated to 10 kcal. The real catalog page includes food id 2.

## Local choices

### No meal indexes

Why. The snapshot reads `MealFoodLog` by primary key. Search does not read `RecentFood`. The legacy indexes are `index_MealFoodLog_mealId`, `index_MealFoodLog_foodId`, `index_MealFoodLog_servingID`, and `index_RecentFood_mealType`.

Other ways. Copy those four indexes. Add an index on `MealLog.date`. The home task reads a day, and this task's tests do not.

### The default-serving expression is `REAL`

Why. `SearchDao` casts that expression to `FLOAT`. SQLite's `FLOAT` affinity is `REAL`, and SQLDelight types the value as `REAL`. The fixture order and food id 2 are unchanged.

Other ways. Keep `CAST AS FLOAT`. Drop the cast. `ROUND(..., 2)` would still see the same values for these rows.

### The search page returns id and name

Why. The ranking test locks the ids and the names. Dedup still uses `imageId`, the macros, and the first measurement. The `Image` join in `SearchDao` only supplied the image bytes.

Other ways. Return every `SearchDao` column, including the image. The Done when list does not assert those columns.

### One food per log call

Why. The snapshot logs one food. That call writes one `MealLog` and one `MealFoodLog`. The meal totals are that food's computed macros. `LogMealUseCase` takes a list and sums it.

Other ways. Accept the list and sum it. The test would pass a one-element list. Reject an empty list. The legacy use case still inserts the meal and returns its id.
