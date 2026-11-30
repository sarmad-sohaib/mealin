# 016 iOS water screen

Task 016. The work log is `docs/work/023-ios-water-screen.md`. `docs/work/021-lets-go-chunk.md` was not edited.

The SwiftUI water screen collects `WaterStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The view shows `consumedMillilitres`, `goalMillilitres`, and `remainingMillilitres` from the state object. It does not add container sizes. The goal on the state is 0. Status stays In progress.

## Committed

- `754286448ab2860d3247f569b0845ef863b20da3` Mark task 016 in progress. Regenerated `docs/BOARD.md`.
- `9e6891174c744051f0bbb95b1f038ba5d8a6a571` Add the failing iOS water screen UI test. No water view in that commit.
- `e67ad376d0108156a1120cca61e24723ae28475e` Show water state from the shared store on iOS.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `9e6891174c744051f0bbb95b1f038ba5d8a6a571` before the view. `WaterScreenTest.testFixtureStateAndRecordedIntent` failed. `XCTAssertTrue` at `WaterScreenTest.swift:10` failed because `waterConsumed` did not exist. The next lookup reported `No matches found for Descendants matching type StaticText`. ** TEST FAILED **. 1 test, 2 failures.

The same command is green on `e67ad376d0108156a1120cca61e24723ae28475e`. ** TEST SUCCEEDED **. 1 test, 0 failures, 8.234 seconds. Simulator iPhone 17, iOS 26.5, id `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green on `e67ad376d0108156a1120cca61e24723ae28475e`. BUILD SUCCESSFUL in 38s. 58 tests, 0 failures: `SharedLogicCommonTest` 1, `SharedLogicIOSTest` 1, `ActivityCaloriesTest` 7, `CalorieBudgetTest` 5, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `CatalogSchemaTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `RecipeStoreTest` 6, `PlatformSeamTest` 2, `WaterDatabaseTest` 3, `WaterStoreTest` 1.

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` succeeded. `agent-device install` then failed:

```
Error (DEVICE_IN_USE): ios device 4E59DF84-C43F-4459-8A5B-CB52EFAD7531 is owned by session "t3-687196a729f1f2fb5effb058" in workspace "/Users/sarmadsohaib/AndroidStudioProjects/MealIn".
```

The hint was to run `agent-device device status --platform ios --udid 4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. That command answered that `device status` reads this machine's device claims, not those on the device's host, and to quote the DEVICE_IN_USE error.

`agent-device open com.sarmad.mealin.MealIn --relaunch` failed with the same owner. `--wait 45000` waited 45003ms and the device stayed busy. The hint offered reusing session `t3-687196a729f1f2fb5effb058` or closing it. This task did not reuse or close that session. `device_screenshot` showed the simulator home screen with MealIn installed. The water screen was not opened through agent-device. The UI test scheme still launched the app through `xcodebuild`. Status stays In progress.

## Local choices

### The UI test target is `iosAppUITests`

Why. Xcode had no test target. The screen test has to run as the `iosAppUITests` scheme on the simulator. Task 032b later owns `iosApp/iosAppUITests/` for journeys. This task creates the target because none existed.

Other ways. Put the test in the app target. That would not be a UI test scheme. Skip the target and only use a preview. The task requires the scheme to be green on a simulator.

### `FixedWaterRepository` stands in for the user database

Why. `SharedGraph` does not construct `WaterStore`. This task cannot add a SQLDelight driver or other sharedLogic source. The app implements `WaterRepository` and passes it to `WaterStore` with `graph.shared.clock`. `goalMillilitres` returns 0. `logWater` does not change the consumed total, so the screen total stays the number already on the state. The nine container names and sizes are the seeded rows. The `-WaterFixture` launch uses Small Glass 250, Travel Bottle 800, and consumed 800.

Other ways. Open `SqlDelightWaterRepository` from Swift. There is no native driver on the app classpath, and adding one is a sharedLogic dependency this task does not own. Show only the fixture, including for a normal launch. The screen a person opens would not list the seeded containers.

### The recorded intent is a text on the screen

Why. An XCUITest cannot read a Swift array inside the app. The view sets `waterRecordedIntent` from `onEnum(of:)` of the intent it passes to `store.apply`. The test reads that text.

Other ways. A unit test that hosts the view in-process and appends to an array. That would not be the `iosAppUITests` scheme. Hide the text from accessibility. The test would not see it.

### SKIE is declared in the root plugins block with `apply false`

Why. The root `build.gradle.kts` loads every plugin once. `:sharedLogic` applies `co.touchlab.skie` 0.10.16. The version is only in `gradle/libs.versions.toml`. There is no SKIE block that turns on default-argument interop. `embedAndSignAppleFrameworkForXcode` is unchanged.

Other ways. Apply the plugin only in `:sharedLogic` without the root line. The root comment says that loads the plugin in more than one classloader. Enable default-argument interop. The decision leaves it off.

### `WaterContainer` is `WaterContainer_` in Swift

Why. The linked framework exports the data class under that Swift name. SQLDelight also generates a `WaterContainer` type. The screen uses the exported name. The Kotlin type is unchanged.

Other ways. Rename the Kotlin class. That edits the water store, which this task does not own.
