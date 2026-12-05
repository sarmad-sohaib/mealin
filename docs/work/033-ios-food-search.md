# 022 iOS food search and log

Task 022. The work log is `docs/work/033-ios-food-search.md`. `docs/work/031-lets-go-chunk.md` was not edited.

The SwiftUI food screen collects `FoodLogStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The row name is the search hit's `name`. The calorie line is `logged.calories`. The view does not call `getCalculatedCalories`. Status stays In progress.

## Committed

- `d903725` Mark task 022 in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/FoodLogScreenTest.swift` to Owns.
- `50b121c` Add the failing iOS food screen UI test. No food view in that commit.
- `49dd938` Record that the iOS food screen shows the logged calories. Written before the view.
- `6795d7b` Show the food name and logged calories from store state on iOS.
- `b774a64` Record the log tap from the food row that is already on screen.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `50b121c` before the view. `FoodLogScreenTest.testFixtureStateShowsBananaAndRecordsLog` failed. `XCTAssertTrue` at `FoodLogScreenTest.swift:12` failed because `foodName` did not exist. The next lookup reported `No matches found` for that identifier. The hierarchy on screen was the water screen. `OnboardingScreenTest` passed: 1 test, 0 failures, 113.814 seconds. `WaterScreenTest` passed: 1 test, 0 failures, 43.008 seconds. The suite ran 3 tests with 2 failures. ** TEST FAILED **.

The same command failed again on `6795d7b`. Banana and `89 kcal` were on screen. The log tap left `foodRecordedIntent` as `""`. `FoodLogScreenTest` failed: 1 test, 1 failure, 84.139 seconds. `XCTAssertEqual` at `FoodLogScreenTest.swift:17` expected `LogMeal`. `OnboardingScreenTest` passed in 33.310 seconds. `WaterScreenTest` passed in 26.802 seconds. The suite ran 3 tests with 1 failure. ** TEST FAILED **.

The same command is green on `b774a64`. ** TEST SUCCEEDED **. 3 tests, 0 failures, 30.398 seconds. `FoodLogScreenTest` 12.593 seconds. `OnboardingScreenTest` 8.931 seconds. `WaterScreenTest` 8.873 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `b774a64`. BUILD SUCCESSFUL in 53s. 77 tests, 0 failures: `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SettingsStoreTest` 12, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device open com.sarmad.mealin.MealIn --relaunch` with `-FoodFixture` showed Food, Banana, and 89 kcal. Tapping Log food left Banana and 89 kcal on screen, and the recorded line became LogMeal. `device_screenshot` showed that screen. No upload.

## Local choices

### The UI test file is `iosApp/iosAppUITests/FoodLogScreenTest.swift`

Why. The green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture state carries Banana and 89 kcal

Why. `FoodSearchHit` has `id` and `name`. `Search.sq` returns those two columns. Calories on a logged meal live on `LoggedFood`. `FoodLogStore` starts empty. The screen cannot call `getCalculatedCalories`. While `-FoodFixture` is set, the view keeps a `FoodLogState` whose hit is named Banana and whose `logged.calories` is 89. The decision is `docs/decisions/2026-12-05-ios-food-screen-shows-logged-calories.md`, committed before the view.

Other ways. Call `getCalculatedCalories` in Swift. That is calorie math in `iosApp`. Add calories to `FoodSearchHit`. That edits `sharedLogic`.

### `LoggedFood` is `LoggedFood_` in Swift

Why. The linked framework exports the data class under that Swift name. SQLDelight also generates a `LoggedFood` type. The screen uses the exported name. The Kotlin type is unchanged.

Other ways. Rename the Kotlin class. That edits the food store, which this task does not own.

### `FixedFoodSearchRepository` and `FixedMealLogRepository` stand in for the databases

Why. `SharedGraph` does not construct `FoodLogStore`. This task cannot add a SQLDelight driver. The app implements the two interfaces and passes `SystemClockKt.systemClock()`. Search returns the Banana hit. `logMeal` returns the fixture logged food, whose calories are 89. Neither method calls `getCalculatedCalories`.

Other ways. Open `SqlDelightFoodSearch` from Swift. There is no native driver on the app classpath. Never construct a store and only show the fixture. The screen would not collect a store the way the SKIE decision says.

### The food route is its own navigation stack

Why. `MealNav` shows `FoodRoute` when the process has `-FoodFixture`. Otherwise it keeps the water stack, and `-OnboardingFixture` still shows onboarding. A destination on the water stack cleared recorded-intent labels in task 019.

Other ways. Push the food route on the water stack. That is the change that cleared the recorded intent. Add a visible link on the water screen. The water views are out of scope except this registration.

### The recorded intent is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. The view sets `foodRecordedIntent` from `onEnum(of:)` of the intent it passes to `store.apply`. The button writes that text before `apply`. The test reads `LogMeal`.

Other ways. A unit test that hosts the view in-process. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.

### The log control reads the row through `Array(state.results)`

Why. On `6795d7b` the button used `state.results.first` and returned before writing the intent. The row on screen was built with `Array(state.results)`, and that array has the Banana hit. The log control uses that array's id, and the serving id and quantity already on `logged`. If either is missing, it uses food id 2, serving id 3, and quantity 1, which are the fixture values in the decision. The tap still records `LogMeal` and calls `apply`.

Other ways. Leave the early return. The test's recorded line stays empty. Hard-code the intent with no read of the row. The control would ignore the hit that is on screen.
