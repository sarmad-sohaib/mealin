# 047 Bookmark store

Task 029. The work log is `docs/work/047-bookmark-store.md`. `docs/work/045-lets-go-chunk.md` was not edited.

Bookmarking writes a stub, then calls task 028's `RecipeStore` for detail. The stub has the id, the title if the list had one, and empty detail fields. The same id is replaced when detail arrives. A failed detail leaves the stub and a `SeamError`. Migration `6.sqm` creates `Bookmark` and no other table. `UserDatabase.Schema.version` is 7.

Decision: `docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md`.

## Committed

- `43f96df602f094ed488c77e7cf9667d19bd381fd` Mark task 029 in progress. Regenerated `docs/BOARD.md`. The Owns list names `CatalogSchemaTest` and the schema-version assertions in `WeighInTest`, `ActivityLogTest`, and `CustomFoodTest`.
- `5d2552b37198fe9bf620572e5a24426ee178d423` Record bookmark rows as user database version 7. Regenerated `docs/decisions/INDEX.md`.
- `e523bb1174ac4ad1996680a3f66f5b3cff698459` Add the failing bookmark stub test. No store or bookmark migration in that commit.
- `c6e7e25bdb8066be46ec9b53d1d8171b71304132` Store a bookmark stub before recipe detail replaces it. Migration `6.sqm` creates `Bookmark`.

## Checks

`./gradlew :sharedLogic:compileAndroidHostTest --offline` failed before `c6e7e25bdb8066be46ec9b53d1d8171b71304132`, while the store and the bookmark migration did not exist. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `Bookmark`, `BookmarkIntent`, and `SqlDelightBookmarkRepository` in `BookmarkStoreTest.kt`. That is the test committed in `e523bb1174ac4ad1996680a3f66f5b3cff698459`.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `c6e7e25bdb8066be46ec9b53d1d8171b71304132`. BUILD SUCCESSFUL in 59s. `testAndroidHostTest` ran 127 tests, 0 failures: `BookmarkStoreTest` 7, `ActivityLogTest` 7, `ActivityCatalogAndroidTest` 1, `WeighInTest` 13, `HomeDayStoreTest` 8, `FoodSearchCatalogAndroidTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `CustomFoodTest` 5, `CustomMealTest` 3, `FoodRecognizerTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 122 tests, 0 failures: `BookmarkStoreTest` 7, `ActivityLogTest` 7, `ActivityCatalogIosTest` 1, `WeighInTest` 13, `HomeDayStoreTest` 8, `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `CustomFoodTest` 5, `CustomMealTest` 3, `FoodRecognizerTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. A collector sees the list title, then the detail title. A 500 response leaves the stub and `SeamError.Transport`. Migrating from 6 to 7 creates `Bookmark`. Migrating from 0 to 1 does not.

## Local choices

### `CatalogSchemaTest` and the schema-version assertions are in this task's Owns

Why. `UserDatabase.Schema.version` is the latest version, not the version a single migrate call stops at. After `6.sqm` the constant is 7. `CatalogSchemaTest`, `WeighInTest`, `ActivityLogTest`, and `CustomFoodTest` still asserted 6. Those files were outside the original Owns list. `docs/decisions/2026-12-01-checklist-before-the-pull-request.md` says to commit the Owns edit first when the required assertion cannot stay where it was. The weigh-in, activity, and custom-food tests still migrate only through their own versions. Only the latest-version constant changed there. `CatalogSchemaTest` still asserts migration 0 to 1 creates no feature tables. Its comment now cites version 7.

Other ways. Leave the assertions at 6. The suite would fail. Read `PRAGMA user_version` after each older step. That rewrites more of tasks 024, 025, and 026 than the constant.

### The collector yields before `MockEngine` returns

Why. The stub is published before `RecipeStore.apply(LoadDetail)`. The test has to record that emission before the response, then record the replacement. Completing a deferred from inside `collect` resumed the engine before the collector waited for the next value, so the replacement was missed. `yield` lets the collector park on the stub. The engine then returns detail.

Other ways. Assert only `state.value` after `apply` returns. That sees the replacement and does not show the stub. Block the engine on a latch the collector completes. That missed the second emission.

### No extra index

Why. Open reads `Bookmark` by primary key. The list and the id set filter on `isBookmarked`. No listed query filters on title or category.

Other ways. Index `isBookmarked`. These tests do not need it.
