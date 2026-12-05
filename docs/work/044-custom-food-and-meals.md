# 044 Custom food and custom meals

Task 026. The work log is `docs/work/044-custom-food-and-meals.md`. `docs/work/041-lets-go-chunk.md` was not edited.

Creating a food assigns the id from the injected generator. The first id is 100001. A generator that returns 50 fails the insert, and catalog food 2 stays 89 kcal. A custom meal stores each food with the task 010 macro snapshot. Changing the catalog calories to 10 leaves that snapshot in place. Servings and the four nutrient groups are stored on the custom food. Listing and deleting a custom meal use those stored rows. The Hilt wrapper is not copied.

Decision: `docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md`.

## Committed

- `a986db16c167f2eb4bcf81a26477dfb7651b39aa` Mark task 026 in progress. Regenerated `docs/BOARD.md`. The Owns list names `CatalogSchemaTest` and the schema-version assertions in `WeighInTest` and `ActivityLogTest`.
- `b40008bc5232b6bde661139df25791b1ac4312ce` Record custom food rows as user database version 6. Regenerated `docs/decisions/INDEX.md`.
- `fa7724af99aa8425bc106a421deecd6bdaa88c2b` Add the failing custom food id and meal snapshot tests. No repository or custom-food migration in that commit.
- `6fc2b8e42b7797e1de223138270b32a943c5fdca` Store custom foods from id 100001 and keep custom meal macros. Migration `5.sqm` creates the tables.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` failed on `fa7724af99aa8425bc106a421deecd6bdaa88c2b`, before the repository and the custom-food migration existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `CustomFoodStore`, `SqlDelightCustomFoodRepository`, `NewCustomFood`, `CustomMealStore`, `SqlDelightCustomMealRepository`, `CustomMealFoodDraft`, and `StoredCustomMealFood` in `CustomFoodTest.kt` and `CustomMealTest.kt`. `iosSimulatorArm64Test` did not finish because that compile failed the build. BUILD FAILED in 49s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `6fc2b8e42b7797e1de223138270b32a943c5fdca`. BUILD SUCCESSFUL in 45s. `testAndroidHostTest` ran 120 tests, 0 failures: `CustomFoodTest` 5, `CustomMealTest` 3, `ActivityLogTest` 7, `ActivityCatalogAndroidTest` 1, `WeighInTest` 13, `HomeDayStoreTest` 8, `FoodSearchCatalogAndroidTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 115 tests, 0 failures: `CustomFoodTest` 5, `CustomMealTest` 3, `ActivityLogTest` 7, `ActivityCatalogIosTest` 1, `WeighInTest` 13, `HomeDayStoreTest` 8, `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. The first custom food id is 100001. An id of 50 throws `IllegalArgumentException` and leaves catalog food 2 at 89 kcal. The custom meal snapshot stays at the value computed from 89 kcal after the fixture food is updated to 10 kcal.

## Local choices

### `CatalogSchemaTest` and the schema-version assertions are in this task's Owns

Why. `UserDatabase.Schema.version` is the latest version, not the version a single migrate call stops at. After `5.sqm` the constant is 6. `CatalogSchemaTest`, `WeighInTest`, and `ActivityLogTest` still asserted 5. Those files were outside the original Owns list. `docs/decisions/2026-12-01-checklist-before-the-pull-request.md` says to commit the Owns edit first when the required assertion cannot stay where it was. The weigh-in and activity tests still migrate only through their own versions. Only the latest-version constant changed there. `CatalogSchemaTest` also asserts migration 0 to 1 does not create the new tables.

Other ways. Leave the assertions at 5. The suite would fail. Read `PRAGMA user_version` after each older step. That rewrites more of tasks 024 and 025 than the constant.

### No extra indexes

Why. The id test reads `CustomFood` by primary key. The serving and nutrient tests read by `foodId`. The meal snapshot reads `CustomMealFood` by `customMealId`. No listed query filters on category or image.

Other ways. Copy the Room indexes on `Food.category`, `Food.imageId`, and the custom-meal id columns. Add an index on `CustomMealFood.foodId`. These tests do not use those paths.

### Delete removes the food rows in the repository

Why. The in-memory driver does not turn on SQLite foreign keys, so `ON DELETE CASCADE` does not run. `DeleteCustomMealUseCase` deletes the food rows and then the meal. The foreign key is still declared, and the snapshot test reads it.

Other ways. Execute `PRAGMA foreign_keys = ON` in the shared driver. That edits a file this task does not own. Rely on cascade alone. The food rows would remain and the delete test would fail.

### The macro snapshot is read from the catalog

Why. A meal log reads `foodMacros` and `servingForLog` from the catalog and stores the task 010 results. The custom meal test uses that same fixture: food 2, serving 3, quantity 2. A custom food is not in the catalog.

Other ways. Fall back to `CustomFood` and `CustomFoodMeasurement` when the catalog has no row. The snapshot test would still pass, and this task's Done when does not save a meal of a custom food. Throw a different error. The meal log already uses this error for a missing catalog food.
