# 025 Onboarding store

Task 017. The work log is `docs/work/025-onboarding-store.md`.

The onboarding store walks the steps and persists a profile. Water target and target weight follow the formulas in the task Outcome. The calorie budget is `calorieBudget` from task 011. The water goal is the value `WaterStore` already reads.

## Committed

- `ae77e91` Mark task 017 in progress. Regenerated `docs/BOARD.md`.
- `21a26d9` Add the failing onboarding fixtures.
- `491a31a` Record that profile rows are user database version 2. Regenerated `docs/decisions/INDEX.md`.
- `07b632c` Persist the onboarding profile and the water goal.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on the fixture commit, before the store and the migration existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `OnboardingStore`, `OnboardingIntent`, `OnboardingStep`, `OnboardingRepository`, `SavedProfile`, and `SqlDelightOnboardingRepository` in `OnboardingStoreTest.kt`. It also reported that `SqlDelightWaterRepository` has no `userDatabase` parameter. `iosSimulatorArm64Test` did not run because that compile failed first. BUILD FAILED in 8s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `07b632c`. BUILD SUCCESSFUL in 35s. `testAndroidHostTest` ran 66 tests, 0 failures: `OnboardingStoreTest` 3, `CatalogSchemaTest` 3, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `ArchitectureFitnessTest` 5, `PlatformSeamTest` 2, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `RecipeStoreTest` 6, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 61 tests, 0 failures: `OnboardingStoreTest` 3, `CatalogSchemaTest` 3, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `RecipeStoreTest` 6, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count.

## Local choices

### Activity multipliers match the names in the task Outcome

Why. `calculateDailyWaterMl` lowercases the activity string and compares it to `AverageDay.name`, which stays uppercase, so every level would take the else factor 1.2. The fixtures expect `MOSTLY_SEATED` 1.0, `LIGHTLY_ACTIVE` 1.1, `MODERATE_ACTIVE` 1.2, `MOSTLY_WALKING` 1.3, and `PHYSICALLY_DEMANDING` and `low` 1.2. The store compares the activity string to those names. Male is 35 ml per kg and female is 30, then the result is clamped to 1500 through 4000.

Other ways. Copy the lowercase `when`. The seated and lightly-active fixtures would fail. Lowercase both sides. The fixtures pass either way, and the task names the levels, not a case fold.

### A maintain target is the current pound weight

Why. `calculateTargetWeight` converts pounds to kilograms and back for every goal, including the else branch. `172 * kgPerLb * (1 / kgPerLb)` is not 172.0, and the fixture expects 172.0. The task says otherwise the target is the current weight and the function returns pounds. The else branch returns that pound value. Lose and gain still use center BMI 21.7, the gender default height, and the 2 kg step. Those doubles match the fixtures. The stored target is that double truncated toward zero, which is 146 for the finished profile. The calorie budget is `calorieBudget` from task 011 with that integer.

Other ways. Return the kilogram round trip for maintain. The male maintain fixture would fail. Round every result to the nearest pound. The lose and gain fixtures are not whole pounds.

### The water repository takes the user database as an optional argument

Why. The finished-profile fixture constructs `SqlDelightWaterRepository` with the user database and reads `goalMillilitres`. That value is `UserPreference.waterTargetMillilitres`. `WaterDatabaseTest` still calls the one-argument constructor and expects 0. That test file is outside Owns. A missing user database, or a database with no preference row, still returns 0. `WaterStore` is unchanged.

Other ways. Require the user database and edit `WaterDatabaseTest`. That file is not in Owns. Change `WaterStore`'s constructor. The task says not to change the water store public API beyond the write the store already reads.

### `CatalogSchemaTest` migrates from 0 to 1

Why. `1.sqm` makes `UserDatabase.Schema.version` 2. `Schema.create` runs the `.sq` files, so it creates `UserProfile` and `UserPreference`. The decision says this test proves migration 1 is still empty by migrating from 0 to 1, and that `Schema.version` is 2. `UserProfile` and `UserPreference` are absent after that step, along with `WaterLog`, `MealFoodLog`, and `WeightLog`. `User.sq` stays the comment-only version 1 file. The same `CREATE TABLE` statements are in the `.sq` files and in `1.sqm`.

Other ways. Leave the test on `Schema.create` and expect version 1. Version is 2, and create builds the profile tables, so it would no longer prove migration 1 is empty. Drop the new table assertions. The old three names would still pass if `1.sqm` ran during the 0 to 1 step.

### No `WeightLog` and no activity history

Why. The decision and the task say this migration creates `UserProfile` and `UserPreference` only. The selected `AverageDay` value is the `activityLevel` column on `UserProfile`. The unread level is `low`, the legacy DAO default the fixture names.

Other ways. Add an activity-level history table. The task says not to. Create `WeightLog` here. That is task 024.
