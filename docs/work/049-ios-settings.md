# 049 iOS settings

Task 031b. The work log is `docs/work/049-ios-settings.md`.

The SwiftUI settings screen collects `SettingsStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The view places `weightUnit`, `waterUnit`, `heightUnit`, `languageCode`, `heightCm`, `ageYears`, `gender`, and `activityLevel` from `SettingsState`. The water unit on the fixture is `oz`. The view does not convert millilitres and does not turn a language code into a language name. Status stays In progress.

## Committed

- `db687ec60b1b68c92d9a9315f1404a0c2b969ebc` Mark task 031b in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/SettingsScreenTest.swift` to Owns.
- `a7195c751f6ec32fc6bdb0dff0d5b29e627be4c6` Add the failing iOS settings screen UI test. No settings view in that commit.
- `e959aaad498ad14b6eefc591cd38fe7f69798d05` Record that the iOS settings screen shows the water unit code. Written before the view. Regenerated `docs/decisions/INDEX.md`.
- `96f4199d3f112465cd3741f2006c9331f3f2c39a` Show settings unit and language codes from store state on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `a7195c751f6ec32fc6bdb0dff0d5b29e627be4c6` before the view. `SettingsScreenTest.testFixtureStateShowsOzAndRecordsUnitIntent` failed. `XCTAssertTrue` at `SettingsScreenTest.swift:13` failed because `settingsWaterUnit` did not exist. The next lookup reported `No matches found` for that identifier. The hierarchy on screen was the water screen (`StaticText` label `Water`). `FoodLogScreenTest` passed: 1 test, 0 failures, 12.763 seconds. `HomeScreenTest` passed: 1 test, 0 failures, 9.445 seconds. `OnboardingScreenTest` passed: 1 test, 0 failures, 7.107 seconds. `RecipeScreenTest` passed: 1 test, 0 failures, 7.487 seconds. `WaterScreenTest` passed: 1 test, 0 failures, 8.404 seconds. The suite ran 6 tests with 2 failures in 63.921 seconds. ** TEST FAILED **.

The same command is green on `96f4199d3f112465cd3741f2006c9331f3f2c39a`. ** TEST SUCCEEDED **. 6 tests, 0 failures, 44.707 seconds. `FoodLogScreenTest` 8.499 seconds. `HomeScreenTest` 8.430 seconds. `OnboardingScreenTest` 6.946 seconds. `RecipeScreenTest` 7.484 seconds. `SettingsScreenTest` 6.627 seconds. `WaterScreenTest` 6.719 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `96f4199d3f112465cd3741f2006c9331f3f2c39a`. BUILD SUCCESSFUL in 34s. 115 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `ActivityCatalogIosTest` 1, `ActivityLogTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CustomFoodTest` 5, `CustomMealTest` 3, `CatalogSchemaTest` 3, `FoodSearchCatalogIosTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `HomeDayStoreTest` 8, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `PlatformSeamTest` 2, `SettingsStoreTest` 12, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device open com.sarmad.mealin.MealIn --relaunch --launch-args -SettingsFixture` failed:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

The same open with `--wait 120000` waited 120006ms and the device stayed busy:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: Waited 120006ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

This task did not reuse or close that session. `device_screenshot` showed the simulator home screen with MealIn installed. The settings screen was not opened through agent-device. The UI test scheme still launched the app through `xcodebuild`. No upload. Status stays In progress.

## Local choices

### The UI test file is `iosApp/iosAppUITests/SettingsScreenTest.swift`

Why. The green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture profile is the state after `SetWaterUnit` `oz`

Why. Task 031a says the state says oz, and that oz is the water unit. `SettingsStoreTest` reads `oz`, `lb`, `cm`, `en`, and height 180 after `SettingsIntent.SetWaterUnit(unit = "oz")`. The seeded profile's age is 30, gender is `MALE`, and activity level is `MOSTLY_SEATED`. That intent does not change them. The decision is `docs/decisions/2026-12-06-ios-settings-shows-the-water-unit-code.md`, committed before the view. While `-SettingsFixture` is set, the repository returns that profile and the view prints `store.state`. The format strings add no sentence. The view does not convert millilitres and does not turn 180 into feet.

Other ways. Convert millilitres to ounces in Swift. That is unit math in `iosApp`. Show the locale display name. `SettingsFragment` does that, and the store test rejects a translated word.

### `FixedSettingsRepository` stands in for the user database

Why. `SharedGraph` does not construct `SettingsStore`. This task does not add a SQLDelight driver. The app implements `SettingsRepository`. A missing profile stays null, which is what the store reads when no row exists. `setWaterUnit` updates the profile when one exists and does not insert when it does not.

Other ways. Open `SqlDelightSettingsRepository` from Swift. There is no native driver on the app classpath. Never construct a store and only show a fixture object. The screen would not collect a store the way the SKIE decision says.

### The settings route is its own navigation stack

Why. `MealNav` shows `SettingsRoute` when the process has `-SettingsFixture`. Otherwise it keeps the current routes. `-OnboardingFixture`, `-FoodFixture`, `-RecipeFixture`, and `-HomeFixture` still win when they are set. A destination on the water stack cleared recorded-intent labels in task 019.

Other ways. Push the settings route on the water stack. That is the change that cleared a recorded intent. Add a visible link on the water screen. The water views are out of scope except this registration.

### The recorded line is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. The view sets `settingsRecordedIntent` from `onEnum(of:)` of the intent it passes to `store.apply`. The button writes that text before `apply`. The test reads `SetWaterUnit oz`. A null water unit sends nothing.

Other ways. A unit test that hosts the view in-process. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.

### The navigation title is `Settings` and the button title is `SetWaterUnit`

Why. The value lines are format strings that place the codes and add no sentence. The screen still needs a title and a control. `Settings` is the word the legacy layout sets with `@string/settings`, and it is the screen name. `SetWaterUnit` is the intent name in `SettingsStore`. Neither line is a translated language name or a converted amount.

Other ways. Title the screen `Water`. That hides this route. Label the button `Ounces` or a millilitre sentence. Those words are not the state code, and a millilitre label would be the conversion this task does not do.
