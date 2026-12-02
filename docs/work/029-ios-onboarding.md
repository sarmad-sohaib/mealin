# 029 iOS onboarding

Task 019. The work log is `docs/work/029-ios-onboarding.md`. `docs/work/027-lets-go-chunk.md` was not edited.

The SwiftUI onboarding screen collects `OnboardingStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The budget on the last step is `OnboardingState.calorieBudget`. The view does not call the budget function. Status stays In progress.

## Committed

- `7962a5d8e40cc0feb0c4d9542b5bc649e383772c` Mark task 019 in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/OnboardingScreenTest.swift` to Owns.
- `1857365ba2a21fb67ce09edd7885fbcb2f11ec5d` Add the failing iOS onboarding UI test. No onboarding view in that commit.
- `e013725d295f0b74e74d4b5c8a62bc2d7de87415` Show the onboarding budget from the shared state on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `1857365ba2a21fb67ce09edd7885fbcb2f11ec5d` before the view. `OnboardingScreenTest.testFinishedStepShowsFedBudgetAndRecordsNext` failed. `XCTAssertTrue` at `OnboardingScreenTest.swift:14` failed because `onboardingBudget` did not exist. The next lookup reported `No matches found` for that identifier. The hierarchy on screen was the water screen. `WaterScreenTest` passed: 1 test, 0 failures, 36.250 seconds. The suite ran 2 tests with 2 failures. ** TEST FAILED **.

The same command is green on `e013725d295f0b74e74d4b5c8a62bc2d7de87415`. ** TEST SUCCEEDED **. 2 tests, 0 failures, 19.315 seconds. `OnboardingScreenTest` 10.877 seconds. `WaterScreenTest` 8.437 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `e013725d295f0b74e74d4b5c8a62bc2d7de87415`. BUILD SUCCESSFUL in 1m 8s. 73 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CatalogSchemaTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `PlatformSeamTest` 2, `SettingsStoreTest` 12, `WaterDatabaseTest` 3, `WaterStoreTest` 1.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device open com.sarmad.mealin.MealIn --relaunch` with `-OnboardingFixture`, `-OnboardingBudget`, and `1800` showed Onboarding, Finished, and 1800. Tapping Next left the step on Finished and the budget on 1800, and the recorded line became Next. `device_screenshot` showed that screen. No upload.

## Local choices

### The UI test file is `iosApp/iosAppUITests/OnboardingScreenTest.swift`

Why. Task 016's green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture state carries the fed budget

Why. `OnboardingStore` sets `calorieBudget` only by calling `calorieBudget`. This task cannot change the store or that function. The test passes `-OnboardingBudget` `1800`. The screen builds an `OnboardingState` whose step is `Finished` and whose `calorieBudget` is that number. The other fields are copied from the store snapshot. The view prints `state.calorieBudget`. It does not call `calorieBudget`. While that argument is present, the screen does not replace its state from later store snapshots, so the fed number stays. The tap still builds `OnboardingIntent.Next`, records it with `onEnum(of:)`, and calls `apply`.

Other ways. Walk the real store until `calorieBudget()` returns 1800. That calls the budget function, and 1800 is not one of the locked budget fixtures. Add a budget argument to `OnboardingStore`. That file is outside Owns.

### The onboarding route is its own navigation stack

Why. `MealNav` shows `OnboardingRoute` when the process has `-OnboardingFixture`. Otherwise it keeps the water `NavigationStack` from task 016. A `navigationDestination` on that water stack left both recorded-intent labels empty after a tap, and `WaterScreenTest` failed.

Other ways. Push the onboarding route on the water stack with `NavigationPath`. That is the change that cleared the recorded intent. Add a visible link on the water screen. The water views are out of scope except this registration, and the water test reads that screen.

### `FixedOnboardingRepository` stands in for the user database

Why. `SharedGraph` does not construct `OnboardingStore`. This task cannot add a SQLDelight driver. The app implements `OnboardingRepository`, passes `AppLocale`, and gives that store to the screen. `profile()` returns nil. `insertProfile` does nothing.

Other ways. Open `SqlDelightOnboardingRepository` from Swift. There is no native driver on the app classpath. Never construct a store and only show the fixture state. The screen would not collect a store the way the SKIE decision says.

### The recorded intent is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. The view sets `onboardingRecordedIntent` from `onEnum(of:)` of the intent it passes to `store.apply`. The button writes that text before `apply` so the test can read it. The test reads `Next`.

Other ways. A unit test that hosts the view in-process. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.
