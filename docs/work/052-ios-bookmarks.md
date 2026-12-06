# 052 iOS bookmarks

Task 029b. The work log is `docs/work/052-ios-bookmarks.md`. `docs/work/050-lets-go-chunk.md` was not edited.

The SwiftUI bookmark screen collects `BookmarkStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The view shows the stub, then the detail, from `BookmarkState`. It sends `BookmarkIntent.Bookmark`. It does not parse recipe JSON and it does not recompute calories. Status stays In progress.

## Committed

- `0a7f10cd3793461a91d1477d698edf650fd18b66` Mark task 029b in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/BookmarkScreenTest.swift` to Owns.
- `631530abea568fac609ce11d5e0954efcd33ca2d` Add the failing iOS bookmark screen UI test. No bookmark view in that commit.
- `f7a1dc9a654c9aa5603ac2947049c41b49aa531d` Record that the iOS bookmark screen shows the stub, then the detail. Written before the view. Regenerated `docs/decisions/INDEX.md`.
- `4ca99a4096a3780c7cdd29e8e5581b6ca4df4a2a` Show the bookmark stub, then the detail, from store state on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `631530abea568fac609ce11d5e0954efcd33ca2d` before the view. `BookmarkScreenTest.testFixtureShowsStubThenDetail` failed. `XCTAssertTrue` at `BookmarkScreenTest.swift:14` failed because `bookmarkTitle` did not exist. The next lookup reported `No matches found` for that identifier. The hierarchy on screen was the water screen (`StaticText` label `Water`). `FoodLogScreenTest` passed: 1 test, 0 failures, 12.231 seconds. `HomeScreenTest` passed: 1 test, 0 failures, 19.798 seconds. `OnboardingScreenTest` passed: 1 test, 0 failures, 17.715 seconds. `RecipeScreenTest` passed: 1 test, 0 failures, 21.189 seconds. `SettingsScreenTest` passed: 1 test, 0 failures, 11.808 seconds. `WaterScreenTest` passed: 1 test, 0 failures, 8.859 seconds. The suite ran 7 tests with 2 failures in 124.147 seconds. ** TEST FAILED **.

The same command is green on `4ca99a4096a3780c7cdd29e8e5581b6ca4df4a2a`. ** TEST SUCCEEDED **. 7 tests, 0 failures, 58.154 seconds. `BookmarkScreenTest` 12.545 seconds. `FoodLogScreenTest` 6.911 seconds. `HomeScreenTest` 8.385 seconds. `OnboardingScreenTest` 7.026 seconds. `RecipeScreenTest` 8.102 seconds. `SettingsScreenTest` 7.856 seconds. `WaterScreenTest` 7.329 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `4ca99a4096a3780c7cdd29e8e5581b6ca4df4a2a`. BUILD SUCCESSFUL in 49s. 126 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `ActivityCatalogIosTest` 1, `ActivityLogTest` 7, `BarcodeResolverTest` 4, `BookmarkStoreTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CustomFoodTest` 5, `CustomMealTest` 3, `CatalogSchemaTest` 3, `FoodSearchCatalogIosTest` 1, `MealLogSnapshotTest` 2, `SearchRankingTest` 1, `HomeDayStoreTest` 8, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `OnboardingStoreTest` 3, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `PlatformSeamTest` 2, `SettingsStoreTest` 12, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `WeighInTest` 13.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device install` of `MealIn.app` and `agent-device open com.sarmad.mealin.MealIn --relaunch --launch-args -BookmarkFixture` failed:

```
Error (DEVICE_IN_USE): ios device 4E59DF84-C43F-4459-8A5B-CB52EFAD7531 is owned by session "t3-366ab1afdb1234abcf519249" in workspace "/Users/sarmadsohaib/.t3/worktrees/MealIn/t3-2db5d4a0-d5840b05070ff7f0". Not dispatched. Next: Inspect the owner with: agent-device device status --platform ios --udid 4E59DF84-C43F-4459-8A5B-CB52EFAD7531
```

The status command returned:

```
`device status` reads this machine's device claims, not those on the device's host, so it is not available through this command. Quote the DEVICE_IN_USE error instead.
```

This task did not reuse or close that session. `device_screenshot` showed the simulator home screen. The bookmark screen was not opened through agent-device. The UI test scheme still launched the app through `xcodebuild`. No upload. Status stays In progress.

## Local choices

### The UI test file is `iosApp/iosAppUITests/BookmarkScreenTest.swift`

Why. The green check is the `iosAppUITests` scheme. That file was not in Owns. The Owns line was committed before the test.

Other ways. Put the test in the app target. That would not be the UI test scheme. Use a preview only. The task requires the scheme on a simulator.

### The fixture states are the stub and the oat detail

Why. `BookmarkStore` starts with no opened bookmark. The screen cannot parse the recipe JSON. While `-BookmarkFixture` is set, the view starts on the stub for id 42 and title Listed oats, then, after `BookmarkIntent.Bookmark`, shows the detail `assertOatDetail` checks. The decision is `docs/decisions/2026-12-06-ios-bookmark-shows-the-stub-then-the-detail.md`, committed before the view. The format strings add no sentence. Time and calories are the stored integers. The view does not call `toFormatMinutes`.

Other ways. Let `BookmarkStore.apply` load `recipes/42` and show that snapshot. Swift has no recorded recipe body. Format time with `toFormatMinutes` and suffix calories with `kcal`. That is the conversion and the added word `BookmarkAdapter` uses.

### `FixedBookmarkRepository` stands in for the user database

Why. `SharedGraph` does not construct `BookmarkStore`. This task does not add a SQLDelight driver. The app implements `BookmarkRepository`. `BookmarkStore` still takes that repository, `RecipeStore`, and `SystemClockKt.systemClock()`.

Other ways. Open `SqlDelightBookmarkRepository` from Swift. There is no native driver on the app classpath. Never construct a store and only show a fixture object. The screen would not collect a store the way the SKIE decision says.

### The bookmark route is its own navigation stack

Why. `MealNav` shows `BookmarkRoute` when the process has `-BookmarkFixture`. Otherwise it keeps the current routes. `-OnboardingFixture`, `-FoodFixture`, `-RecipeFixture`, `-HomeFixture`, and `-SettingsFixture` still win when they are set. A destination on the water stack cleared recorded-intent labels in task 019.

Other ways. Push the bookmark route on the water stack. That is the change that cleared a recorded intent. Add a visible link on the water screen. The water views are out of scope except this registration.

### The recorded line is text on the screen

Why. An XCUITest cannot read a Swift value inside the app. The view sets `bookmarkRecordedIntent` from `onEnum(of:)` of the intent it passes to `store.apply`. The button writes that text before `apply`. The test reads `Bookmark 42 Listed oats`.

Other ways. A unit test that hosts the view in-process. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.
