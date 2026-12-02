# 026 Settings store

Task 031. The work log is `docs/work/026-settings-store.md`.

The settings store updates the profile rows from user migration `1.sqm`. It stores the weight, water, and height unit codes, the profile fields, and a language code. The state returns those codes.

## Committed

- `4ce1443` Mark task 031 in progress. Regenerated `docs/BOARD.md`.
- `253aa75` Add the failing settings store tests.
- `561a41e` Record the settings query file task 031 updates.
- `c0819d5` Persist settings on the profile rows.
- Merge `master` after task 017 landed. The pull request had targeted `task/017-onboarding-store`, so the CI workflow, which runs only for `master`, never started. Task 031 stays In progress. Tasks 018, 019, and 020 stay Ready and are not started.
- Retrigger CI after the base became `master`. The push of that merge ran while the base was still `task/017-onboarding-store`, and editing the base does not start `.github/workflows/ci.yml`. Head `ed09856` had zero check runs.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` failed on `253aa75`, before the store existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `SettingsStore`, `SettingsIntent`, `SettingsState`, and `SqlDelightSettingsRepository` in `SettingsStoreTest.kt`. `iosSimulatorArm64Test` did not run because that compile failed first. BUILD FAILED in 9s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green on `c0819d5`. BUILD SUCCESSFUL in 32s. `testAndroidHostTest` ran 78 tests, 0 failures: `SettingsStoreTest` 12, `OnboardingStoreTest` 3, `CatalogSchemaTest` 3, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `ArchitectureFitnessTest` 5, `PlatformSeamTest` 2, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `RecipeStoreTest` 6, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 73 tests, 0 failures: `SettingsStoreTest` 12, `OnboardingStoreTest` 3, `CatalogSchemaTest` 3, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `RecipeStoreTest` 6, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. The `--offline` flag used the Gradle cache already on this machine.

## Local choices

### Update queries live in `Settings.sq`

Why. The task says not to edit a SQLDelight migration and not to add a table. Task 017 owns the profile `.sq` files, `1.sqm`, and the onboarding package. The user database source set compiles every `.sq` file under `sqldelight/user`. `Settings.sq` only updates the existing `UserProfile` and `UserPreference` rows. `CatalogSchemaTest` still sees schema version 2.

Other ways. Add the `UPDATE` statements to `UserProfile.sq` and `UserPreference.sq`. Those files are the schema task 017 owns. Run raw SQL through the driver. The rest of the user database uses generated queries.

### Replace writes height, age, and gender

Why. `UpdateUserUseCase` replaces a `User`. That type has name, image, age, height, gender, and two dates. `UserProfile` stores height, age, gender, and the activity level. The task says to update the rows that exist and not to add a table. The replace writes height, age, and gender. Activity level is not on `User`, so it stays. Name, image, and the dates have no columns.

Other ways. Add those columns to the profile. That edits the migration. Delete the row and insert a new one. The read is `ORDER BY id LIMIT 1`, so a new insert would not replace the row the store reads.

### The store does not convert a number

Why. The task says this store only stores the selected unit, and unit conversion of a number still calls the task 010 functions. `GetHeightUseCase` also builds a display sentence for centimetres or for feet and inches. The strings decision says shared code returns codes. The state keeps `heightCm` and the unit code. The store does not call the conversion functions because it does not convert.

Other ways. Call `centimetersToFeetInches` and `toFeet` and put the feet in state. The store would own a display conversion the task leaves on the task 010 functions. Copy the 2.54 division into the store. That is a second implementation of the conversion.

### A missing profile reads height 0 and null codes

Why. `GetHeightUseCase` returns 0 when the height is null or 0. The get-unit use cases emit null when nothing is stored. An update with no row does not insert. Onboarding inserts the rows. The read returns a profile only when both rows exist, because onboarding writes them in one transaction and the settings state is the body and the units together.

Other ways. Invent a default unit. The task says not to invent a value. Insert a row on the first settings write. The task says to update the rows task 017 created. Return the body when the preference row is missing. The tests seed both rows or neither, and onboarding does not leave a half profile.
