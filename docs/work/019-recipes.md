# 028 Recipes

Task 028. The work log is `docs/work/019-recipes.md`. `docs/work/016-lets-go-chunk.md` and `docs/work/017-platform-seams.md` were not edited. Task 014 owns `docs/work/018-log-water.md` on its own branch, so this log skips 018.

The recipe store lists, loads filter choices, and loads detail through the Ktor client from task 013. The catalog `Recipe` table is not read. SQLDelight, `com.sarmad.mealin.seam`, and `AppGraph` were not edited. There are no bookmarks and no Android or iOS screens.

Decision: `docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md`.

## Committed

- `dace125ff37afafdf917748f28d551c96178fd68` Mark task 028 in progress. Regenerated `docs/BOARD.md`.
- `a4b8a257604d4b238fd79c56f7d002d7df4af95d` Record that the recipe list calls the filtered page. Regenerated `docs/decisions/INDEX.md`.
- `e7458270ad725ef37c5a917a8c58e09ee7b14119` Add the failing recipe store tests. No store in that commit.
- `e26d0309c3ba0ab97485f93a598daf7444aae2ac` Load recipe list, filters, and detail through the Ktor client.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `e7458270ad725ef37c5a917a8c58e09ee7b14119`'s tests before that commit. `compileAndroidHostTest` and `compileTestKotlinIosSimulatorArm64` both failed. The compiler errors were unresolved recipe types, including `RecipeStore`. The build reported 2 failures and finished in 11s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` was green on `e26d0309c3ba0ab97485f93a598daf7444aae2ac` before this log. The build finished in 52s. `testAndroidHostTest` ran 59 tests, 0 failures: `RecipeStoreTest` 6, `PlatformSeamTest` 2, `ArchitectureFitnessTest` 5, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 54 tests, 0 failures: `RecipeStoreTest` 6, `PlatformSeamTest` 2, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1.

## Local choices

### The recorded JSON is quoted in the test

Why. `sharedLogic/src/commonTest/resources/recipes/list.json`, `filters.json`, and `detail.json` are the fixtures. `commonTest` runs on the Android host and on the simulator. Reading those files from both needs a platform API or a new `expect`/`actual`. This task does not add an `expect`/`actual`. `RecipeStoreTest` quotes each file, and `MockEngine` returns that quote. The quote and the file are the same bytes: `list.json` is 206 bytes, `filters.json` is 210, and `detail.json` is 570. None of them ends with a newline.

Other ways. `expect`/`actual` resource loading. Generate a Kotlin constant from the file in Gradle. The quote is the smaller change.

### The store exposes one `StateFlow` and accepts intents

Why. `docs/decisions/2026-11-27-screen-store-in-shared-logic.md` says a screen store holds immutable state, accepts intents, and exposes a `StateFlow`. Tasks 028a and 028b render that store and send intents, and neither task edits `sharedLogic`. `RecipeStore.apply` handles `LoadList`, `LoadFilters`, and `LoadDetail`. The caller passes the base URL and the existing `HttpClient`. Tests pass `https://example.test` and `mealHttpClient`. No production host is written down.

Other ways. Suspend functions that return `RemoteBody` and no `StateFlow`. The screen tasks would then have no store to render, and they cannot add one in `sharedLogic`.

### The envelope `message` stays off the state

Why. Shared code returns `SeamError` codes. `readJson` already maps a non-success response and a thrown client failure to `SeamError.Transport`, and a body that will not decode to `SeamError.Unreadable`. The JSON envelope's `message` is decoded so the body parses, then dropped. The legacy sentence "Failed to fetch recipes" is not copied. A readable body with `status_code` false still publishes the decoded list, filters, or detail, because that flag is not `Transport` or `Unreadable`.

Other ways. Copy `message` onto `RecipeState`. The apps would display an English sentence from shared code. Add a new `SeamError` for `status_code` false. That code is not on the seam, and this task does not edit the seam.

### `bookmarkState` is accepted on a list row and not stored

Why. The existing client's JSON parser rejects unknown keys. The legacy list row includes `bookmarkState`. The wire row accepts it, with default 0 when the key is absent, and `RecipeSummary` does not keep it. Bookmarks are task 029. The checked-in list fixture omits the key.

Other ways. Omit `bookmarkState` from the wire row. A body that includes the key would fail as `SeamError.Unreadable`.
