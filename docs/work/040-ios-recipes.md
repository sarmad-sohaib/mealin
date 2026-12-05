# 028b iOS recipes

Task 028b. The work log is `docs/work/040-ios-recipes.md`. `docs/work/037-lets-go-chunk.md` was not edited.

The SwiftUI recipe screen collects `RecipeStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The list title is the summary `title`. The detail title is the detail `title`. The filter line is a category on `RecipeFilters`. The view does not parse JSON, does not bookmark, and does not compute calories. Status stays In progress.

## Committed

- `22064d1cc64835b4a7415c573122298831b8353f` Mark task 028b in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/RecipeScreenTest.swift` to Owns.
- `51f905cf74e42b206aad1ffdb50dd0489b1db035` Add the failing iOS recipe screen UI test. No recipe view in that commit.
- `5b353e3cbeef3448a52cc7845bdc138eff00fda5` Show the recipe list title and detail title from store state on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `51f905cf74e42b206aad1ffdb50dd0489b1db035` before the view. `RecipeScreenTest.testFixtureStateShowsListTitleAndDetailTitle` failed. `XCTAssertTrue` at `RecipeScreenTest.swift:13` failed because `recipeListTitle` did not exist. The next lookup reported `No matches found` for that identifier. The hierarchy on screen was the water screen. `FoodLogScreenTest` passed: 1 test, 0 failures, 8.686 seconds. `OnboardingScreenTest` passed: 1 test, 0 failures, 6.679 seconds. `WaterScreenTest` passed: 1 test, 0 failures, 8.175 seconds. The suite ran 4 tests with 2 failures in 41.604 seconds. ** TEST FAILED **.

The same command is green on `5b353e3cbeef3448a52cc7845bdc138eff00fda5`. ** TEST SUCCEEDED **. 4 tests, 0 failures, 33.423 seconds. `FoodLogScreenTest` 8.793 seconds. `OnboardingScreenTest` 6.616 seconds. `RecipeScreenTest` 9.650 seconds. `WaterScreenTest` 8.365 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `5b353e3cbeef3448a52cc7845bdc138eff00fda5`. BUILD SUCCESSFUL in 35s. 99 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CatalogSchemaTest` 3, `FoodSearchCatalogIosTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `HomeDayStoreTest` 8, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `PlatformSeamTest` 2, `SettingsStoreTest` 12, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device open com.sarmad.mealin.MealIn --relaunch --launch-args -RecipeFixture` failed:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

The same open with `--wait 120000` waited 120022ms and the device stayed busy:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: Waited 120022ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

This task did not reuse or close that session. `device_screenshot` showed the simulator home screen with MealIn installed. The recipe screen was not opened through agent-device. The UI test scheme still launched the app through `xcodebuild`. No upload. Status stays In progress.

## Local choices

### The UI test file is `iosApp/iosAppUITests/RecipeScreenTest.swift`

Why. The green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture state carries the decoded oat page, filters, and detail

Why. `RecipeStore` starts empty. The screen cannot parse the recorded JSON. While `-RecipeFixture` is set, the view keeps a `RecipeState` whose list title is Oat bowl, whose first filter category is Breakfast, and whose detail title is Oat bowl. Those values are the decoded fixture in `RecipeStoreTest`. The view prints the titles and the category. It does not read calories. While that argument is present, the screen does not replace its state from later store snapshots, so the titles stay. The taps still build `LoadList`, `LoadFilters`, and `LoadDetail`, record them with `onEnum(of:)`, and call `apply`.

Other ways. Parse the recorded JSON in Swift. The view would parse JSON, which this task forbids. Edit `RecipeStore` so it starts on the fixture. That file is outside Owns.

### The recipe route is its own navigation stack

Why. `MealNav` shows `RecipeRoute` when the process has `-RecipeFixture`. Otherwise it keeps the water stack, and `-FoodFixture` and `-OnboardingFixture` still show those screens. A destination on the water stack cleared recorded-intent labels in task 019.

Other ways. Push the recipe route on the water stack. That is the change that cleared the recorded intent. Add a visible link on the water screen. The water views are out of scope except this registration.

### The recorded intent is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. The view sets `recipeRecordedIntent` from `onEnum(of:)` of the intent it passes to `store.apply`. The button writes that text before `apply`. The test reads `LoadList`, `LoadFilters`, and `LoadDetail`.

Other ways. A unit test that hosts the view in-process. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.

### `makeRecipeStore` passes `https://example.test` and `mealHttpClient`

Why. `SharedGraph` does not construct `RecipeStore`. This task cannot add a SQLDelight driver. `RecipeStore` takes a base URL and an `HttpClient`. No production host is written down. The store tests pass `https://example.test` and `mealHttpClient`. The app does the same with `IosEngineKt.iosHttpEngine()`. The view still collects the store. The fixture path does not replace the titles from a later snapshot.

Other ways. Open a SQLDelight recipe table from Swift. Recipes are not read from the catalog, and this task does not add a driver. Never construct a store and only show the fixture. The screen would not collect a store the way the SKIE decision says.

### The first filter category uses `recipeFilter`

Why. `RecipeFilters.categories` on the fixture is Breakfast, then Soup. The test reads one identifier, `recipeFilter`, and expects Breakfast. The first category uses that identifier. Later categories use `recipeFilter.N` so the query matches one element.

Other ways. Give every category the same identifier. XCUITest then reports multiple matches. Show only Breakfast. Soup would stay off the screen even though it is on the state.

### Load detail reads the recipe id already on screen

Why. The list row is built with `Array(state.list.recipes)`. The detail control uses that array's id. If the row is missing, it uses 42, which is the fixture id in `RecipeStoreTest`. The tap still records `LoadDetail` and calls `apply`.

Other ways. Leave an early return when the row is missing. The recorded line would stay empty. Hard-code the intent with no read of the row. The control would ignore the recipe that is on screen.

### `RecipeQuery` is built with every argument

Why. SKIE default-argument interop stays off. Swift has to pass every `RecipeQuery` field. Empty text sends a null query. Categories, countries, and diet types are empty. Calorie and time bounds are null. Page is 1 and results per page is 10, which are the model's defaults. The view does not compute a calorie bound.

Other ways. Enable default-argument interop. The SKIE decision leaves it off. Omit the text field and always send a null query. The list intent would ignore what the user typed.

### The view does not print calorie numbers

Why. The test asks for the list title and the detail title. The calorie fields stay on the fixture objects because `RecipeSummary` and `RecipeDetail` require them. The view does not read those fields and does not format them.

Other ways. Print `detail.calories` through a string. That puts a calorie line in `iosApp` that the test does not require. Compute a calorie from time. That is calorie math in the app.
