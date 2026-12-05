# 023b iOS home

Task 023b. The work log is `docs/work/043-ios-home.md`. `docs/work/041-lets-go-chunk.md` was not edited.

The SwiftUI home screen collects `HomeDayStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The view prints `eaten`, `burned`, `remaining`, `breakfast`, `lunch`, `dinner`, `snacks`, and `waterMillilitres` from `HomeDayState`. It does not subtract calories, does not show macro gram budgets, and does not add HealthKit. Status stays In progress.

## Committed

- `5b0424616d42ee99539657c675bc6c7b982ca4e7` Mark task 023b in progress. Regenerated `docs/BOARD.md`.
- `3758bc3f68913499b65cf97732ba45804d461e95` Let task 023b own `iosApp/iosAppUITests/HomeScreenTest.swift`.
- `8ee219036faa698a253a677de7a460b10d15fb76` Add the failing iOS home screen UI test. No home view in that commit.
- `3b4eb1fcc10225ab1b003aac860b133a3f1df81a` Show the home day from store state on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `8ee219036faa698a253a677de7a460b10d15fb76` before the view. `HomeScreenTest.testFixtureStateShowsEatenBurnedAndRemaining` failed. `XCTAssertTrue` at `HomeScreenTest.swift:13` failed because `homeEaten` did not exist. The next lookup reported `No matches found` for that identifier. The hierarchy on screen was the water screen (`StaticText` label `Water`). `FoodLogScreenTest` passed: 1 test, 0 failures, 11.073 seconds. `OnboardingScreenTest` passed: 1 test, 0 failures, 8.314 seconds. `RecipeScreenTest` passed: 1 test, 0 failures, 8.819 seconds. `WaterScreenTest` passed: 1 test, 0 failures, 8.234 seconds. The suite ran 5 tests with 2 failures in 56.241 seconds. ** TEST FAILED **.

The same command is green on `3b4eb1fcc10225ab1b003aac860b133a3f1df81a`. ** TEST SUCCEEDED **. 5 tests, 0 failures, 41.056 seconds. `FoodLogScreenTest` 9.745 seconds. `HomeScreenTest` 9.591 seconds. `OnboardingScreenTest` 6.969 seconds. `RecipeScreenTest` 7.586 seconds. `WaterScreenTest` 7.165 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `3b4eb1fcc10225ab1b003aac860b133a3f1df81a`. BUILD SUCCESSFUL in 33s. 107 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `ActivityCatalogIosTest` 1, `ActivityLogTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CatalogSchemaTest` 3, `FoodSearchCatalogIosTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `HomeDayStoreTest` 8, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `PlatformSeamTest` 2, `SettingsStoreTest` 12, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device install` then `open com.sarmad.mealin.MealIn --relaunch --launch-args -HomeFixture` failed:

```
Error (DEVICE_IN_USE): ios device 4E59DF84-C43F-4459-8A5B-CB52EFAD7531 is owned by session "t3-366ab1afdb1234abcf519249" in workspace "/Users/sarmadsohaib/.t3/worktrees/MealIn/t3-2db5d4a0-d5840b05070ff7f0". Not dispatched. Next: Inspect the owner with: agent-device device status --platform ios --udid 4E59DF84-C43F-4459-8A5B-CB52EFAD7531
```

The status command answered:

```
`device status` reads this machine's device claims, not those on the device's host, so it is not available through this command. Quote the DEVICE_IN_USE error instead.
```

The same open later failed:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

The same open with `--wait 120000` waited 120006ms and the device stayed busy:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: Waited 120006ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

This task did not reuse or close that session. `device_screenshot` showed the simulator home screen with MealIn installed. The home screen was not opened through agent-device. The UI test scheme still launched the app through `xcodebuild`. No upload. Status stays In progress.

## Local choices

### The UI test file is `iosApp/iosAppUITests/HomeScreenTest.swift`

Why. The green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture fields other than eaten, burned, and remaining are 0

Why. The task names eaten 100, burned 40, and remaining 0. It does not name the other `HomeDayState` fields. The fixture sets `date`, `breakfast`, `lunch`, `dinner`, `snacks`, `waterMillilitres`, `proteinBudgetGrams`, `carbBudgetGrams`, and `fatBudgetGrams` to 0. The view prints the meal totals and `waterMillilitres`. It does not read the macro gram budgets.

Other ways. Leave the constructor arguments off. `HomeDayState` requires every field. Copy a day from `HomeDayStoreTest`. That test's eaten and remaining are not 100 and 0.

### The home route is its own navigation stack

Why. `MealNav` shows `HomeRoute` when the process has `-HomeFixture`. Otherwise it keeps the current routes. `-OnboardingFixture`, `-FoodFixture`, and `-RecipeFixture` still win when they are set. `-WaterFixture` still falls through to the water screen.

Other ways. Push the home route on the water stack. That is the change that cleared a recorded intent in task 019. Add a visible link on the water screen. The water views are out of scope except this registration.

### The recorded line is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. Show day builds `HomeDayIntentShowDay` with the date already on the state, records `ShowDay` from `onEnum(of:)`, and calls `apply`. A meal shortcut records the string `HomeFragment.navigateToMealDetails` passes. Those strings are `breakfast`, `lunch`, `dinner`, and `snack`. The snacks control passes `snack`. There is no meal-shortcut intent on `HomeDayIntent`. While `-HomeFixture` is set, the screen does not replace its state from later store snapshots, so eaten 100, burned 40, and remaining 0 stay.

Other ways. Add a meal intent in `sharedLogic`. That package is outside Owns. Record `snacks` because the state field has that name. The legacy call passes `snack`.

### `makeHomeStore` uses the existing `HomeDayStore` constructor

Why. `SharedGraph` does not construct `HomeDayStore`, and this task does not edit it. `DayMeals` and `DayBudget` have no constructor outside the store tests. `FixedDayMeals` and `FixedDayBudget` return 0. Water uses the existing `FixedWaterRepository` with no containers and consumed 0. Burn is `ZeroDayBurn.shared`. The clock is `SystemClockKt.systemClock()`. No production host is written down. The view still collects the store. The fixture path does not replace the numbers from a later snapshot.

Other ways. Open a user database from Swift and pass the SQLDelight repositories. This task does not add a driver, and `DayMeals` still has no production class. Never construct a store and only show the fixture. The screen would not collect a store the way the SKIE decision says.

### The numbers are the state's integers

Why. The test expects the texts `100`, `40`, and `0`. The view prints `state.eaten`, `state.burned`, and `state.remaining`. The meal totals and `waterMillilitres` use the same decimal text. Labels live in `Localizable.strings`. The view does not append a unit and does not subtract.

Other ways. Format the lines as `100 kcal`. The test would then be asserting a unit this task does not name. Compute remaining in the view. The screen would own calorie math.
