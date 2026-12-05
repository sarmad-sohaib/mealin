# 030 Food recognizer

Task 030. The work log is `docs/work/036-food-recognizer.md`. The chunk log `docs/work/031-lets-go-chunk.md` was not edited.

`FoodRecognizer` is the interface the apps call. `describe` posts a text prompt and `scan` posts a JPEG payload. Both post to `recognize` on a base URL the caller passes. One recorded body is the response. `MealFoodLog` has no source column, so the foods are returned and this task does not write a meal log. There is no camera UI and no Remote Config gate.

Decision: `docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md`.

## Committed

- `146bb591c47072436183962880972b2eb6171a23` Mark task 030 in progress. Regenerated `docs/BOARD.md`.
- `a4b136ce05d6c9ddf739a9c785f3bacbc1be4361` Record that photo and text share one recognizer response. Regenerated `docs/decisions/INDEX.md`.
- `a9a686f12625254bc71d71aaf6365ab8e25be642` Add the failing food recognizer fixture test. No recognizer in that commit.
- `c962c61170c94f7fb803cc0837e66c4d7a1833a6` Decode a photo or a text prompt into food rows.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `a9a686f12625254bc71d71aaf6365ab8e25be642` before that commit. `compileAndroidHostTest` failed. The compiler errors in `FoodRecognizerTest.kt` were unresolved `FoodRecognizer`, `HttpFoodRecognizer`, `describe`, `RecognizerResult`, and `RecognizedFood`, plus three `Cannot infer type for type parameter 'T'` errors on the assertions that use those types. `compileTestKotlinIosSimulatorArm64` did not run. Gradle stopped after `compileAndroidHostTest`. The build reported that task failure and finished in 1m 26s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` was green on `c962c61170c94f7fb803cc0837e66c4d7a1833a6` before this log. The build finished in 3m 37s. `testAndroidHostTest` ran 83 tests, 0 failures: `FoodRecognizerTest` 1, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `PlatformSeamTest` 2, `ArchitectureFitnessTest` 5, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `FoodSearchCatalogAndroidTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `OnboardingStoreTest` 3, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 78 tests, 0 failures: `FoodRecognizerTest` 1, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `PlatformSeamTest` 2, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `FoodSearchCatalogIosTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `OnboardingStoreTest` 3, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1.

## Local choices

### The recorded JSON is quoted in the test

Why. `sharedLogic/src/commonTest/resources/recognizer/recorded.json` is the fixture. `commonTest` runs on the Android host and on the simulator. Reading that file from both needs a platform API or a new `expect`/`actual`. This task does not add an `expect`/`actual`. `FoodRecognizerTest` quotes the file, and `MockEngine` returns that quote. The quote and the file are the same bytes. `recorded.json` is 221 bytes and does not end with a newline.

Other ways. `expect`/`actual` resource loading. Generate a Kotlin constant from the file in Gradle. The quote is the smaller change.
