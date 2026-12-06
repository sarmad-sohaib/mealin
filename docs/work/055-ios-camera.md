# 055 iOS camera

Task 030b. The work log is `docs/work/055-ios-camera.md`. `docs/work/053-lets-go-chunk.md` was not edited.

The SwiftUI camera screen calls `FoodRecognizer` the way `docs/decisions/2026-12-06-ios-camera-shows-the-recognizer-food-name.md` says. There is no camera store. Copy stays in `Localizable.strings`. The view shows `Foods.combinedName`. It sends `describe(prompt:)` with the describe field and `scan(photo:)` with image bytes. It does not parse `recorded.json` and it does not recompute calories. Status stays In progress.

## Committed

- `4a2c31659f7d5db6a364c5365fba9c34d37208ff` Mark task 030b in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/CameraScreenTest.swift` to Owns.
- `3da8229ffe9afdb47c73d74f3f692f09b8540749` Add the failing iOS camera screen UI test. No camera view in that commit.
- `b4e0d411fba85c094f8c3f41f97d1234fefbfa1f` Record that the iOS camera screen shows the recognizer food name. Written before the view. Regenerated `docs/decisions/INDEX.md`.
- `45cfffa9fd01094a59f8fbbbf8eb51b0502db58c` Show the recognizer food name from describe and scan on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `3da8229ffe9afdb47c73d74f3f692f09b8540749` before the view. `CameraScreenTest.testDescribeShowsFixtureFoodName` failed. `XCTAssertTrue` at `CameraScreenTest.swift:15` failed because `cameraDescribe` did not exist. The next lookup reported `No matches found` for that text field. The app on screen was MealIn, and the hierarchy had no text field. `BookmarkScreenTest` passed: 1 test, 0 failures, 9.987 seconds. `FoodLogScreenTest` passed: 1 test, 0 failures, 6.475 seconds. `HomeScreenTest` passed: 1 test, 0 failures, 6.933 seconds. `OnboardingScreenTest` passed: 1 test, 0 failures, 5.330 seconds. `RecipeScreenTest` passed: 1 test, 0 failures, 6.165 seconds. `SettingsScreenTest` passed: 1 test, 0 failures, 5.334 seconds. `WaterScreenTest` passed: 1 test, 0 failures, 5.638 seconds. The suite ran 8 tests with 2 failures in 62.726 seconds. ** TEST FAILED **.

The same command is green on `45cfffa9fd01094a59f8fbbbf8eb51b0502db58c`. ** TEST SUCCEEDED **. 8 tests, 0 failures, 54.398 seconds. `BookmarkScreenTest` 7.845 seconds. `CameraScreenTest` 9.319 seconds. `FoodLogScreenTest` 6.029 seconds. `HomeScreenTest` 6.995 seconds. `OnboardingScreenTest` 5.641 seconds. `RecipeScreenTest` 7.319 seconds. `SettingsScreenTest` 5.463 seconds. `WaterScreenTest` 5.786 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

The project has no scheme named `iosApp`. `xcodebuild -scheme iosApp` reports that. The shared scheme is `iosAppUITests`. Its launch action is the `iosApp` target, `MealIn.app`. That test command launched `com.sarmad.mealin.MealIn`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `45cfffa9fd01094a59f8fbbbf8eb51b0502db58c`. BUILD SUCCESSFUL in 45s. 126 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `ActivityCatalogIosTest` 1, `ActivityLogTest` 7, `BarcodeResolverTest` 4, `BookmarkStoreTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CustomFoodTest` 5, `CustomMealTest` 3, `CatalogSchemaTest` 3, `FoodSearchCatalogIosTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `HomeDayStoreTest` 8, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `PlatformSeamTest` 2, `SettingsStoreTest` 12, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device open com.sarmad.mealin.MealIn --relaunch --launch-args -CameraFixture` failed:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

The same open with `--wait 120000` waited 120010ms and the device stayed busy:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: Waited 120010ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

This task did not reuse or close that session and did not open another simulator. `device_screenshot` showed the simulator home screen with MealIn installed. The camera screen was not opened through agent-device. The UI test scheme still launched the app through `xcodebuild`. No upload. Status stays In progress.

## Local choices

### The UI test file is `iosApp/iosAppUITests/CameraScreenTest.swift`

Why. The green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture result is the foods result `FoodRecognizerTest` builds

Why. There is no camera store, and this task does not touch `sharedLogic`. `combined_food_name` is `Oats and milk`. The view shows that name from `RecognizerResult` and does not parse `recorded.json`. The decision is `docs/decisions/2026-12-06-ios-camera-shows-the-recognizer-food-name.md`, committed before the view. The describe prompt the test types is `oats and milk`. The scan bytes are `1`, `2`, and `3`.

Other ways. Add a `CameraStore` in `:sharedLogic`. This task does not touch `sharedLogic`. Open `AVCaptureSession` on the simulator. The view test must not require a device camera.

### `FixedFoodRecognizer` stands in for `HttpFoodRecognizer`

Why. Task 030 writes no production host. The screen does not construct `HttpFoodRecognizer`. SKIE's suspend witnesses on `FoodRecognizer` are `__describe` and `__scan`. Implementing both the async witness and the completion-handler witness on `NSObject` collides on one Objective-C selector. The fixture class is not an `NSObject`, and it implements the async witnesses. The view still calls `describe(prompt:)` and `scan(photo:)`.

Other ways. Construct `HttpFoodRecognizer` with an invented host. The recognizer decision writes no production host. Subclass `HttpFoodRecognizer`. That class is restricted from subclassing.

### The camera route is its own navigation stack

Why. `MealNav` shows `CameraRoute` when the process has `-CameraFixture`. Otherwise it keeps the current routes. `-OnboardingFixture`, `-FoodFixture`, `-RecipeFixture`, `-HomeFixture`, `-SettingsFixture`, and `-BookmarkFixture` still win when they are set. A destination on the water stack cleared recorded-intent labels in task 019.

Other ways. Push the camera route on the water stack. That is the change that cleared a recorded intent. Add a visible link on the water screen. The water views are out of scope except this registration.

### The recorded line is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. The view writes `Describe` plus the field text, and `Scan` plus the photo bytes, before the recognizer call. The test reads `Describe oats and milk` and `Scan 1 2 3`.

Other ways. A unit test that hosts the view in-process. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.

### The words are Scan, Describe, and Analyze

Why. Those are the `scan`, `describe`, and `analyze` entries the legacy screens use. The navigation title is `Scan`. The field is `Describe`. The text control is `Analyze`. The photo control is `Scan`. The food name line is `%@` around `combinedName`.

Other ways. Title the screen `Water`. That hides this route. Add a sentence such as a calorie total. The view does not recompute calories, and that sentence is not one of those three entries.
