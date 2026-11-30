# 015 Android water screen

Task 015. The work log is `docs/work/022-android-water-screen.md`. `docs/work/021-lets-go-chunk.md` was not edited.

The Android water screen renders `WaterState` and sends `WaterIntent`. Copy is in `strings_water.xml`. The screen does not add millilitres. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/water/WaterScreenTest.kt`. No screen in that commit.

## Checks

`./gradlew :androidApp:connectedDebugAndroidTest` failed on the UI test commit before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `water_consumed`, `water_goal`, `water_remaining`, `water_log`, and `WaterScreen`. The `intent` lambda could not be inferred because `WaterScreen` does not exist. BUILD FAILED in 28s.

## Local choices

### The host constructs WaterStore with a repository that returns no rows

Why. `WaterScreen` only draws `WaterState` and sends `WaterIntent`. `MealNavHost` is what calls `WaterStore`. androidApp has no SQLite driver, and this task does not add a dependency or edit `gradle/libs.versions.toml`. `SqlDelightWaterRepository.goalMillilitres` returns 0, and `ClosedWaterRepository` does too. It does not add container sizes. The UI test does not use it. The fixture state already has consumed 1300, goal 1750, and remaining 640.

Other ways. Add `androidx.sqlite:sqlite-bundled` to androidApp and open `WaterDatabase`. That is a new dependency. Leave `setContent` on the greeting until a later task opens the user database. The device would not show this screen.

### The UI test is an instrumentation under androidTest

Why. `connectedDebugAndroidTest` has to run on an emulator. Compose UI test and Espresso are not on the androidApp classpath, and this task does not add a dependency. `WaterScreenTest` starts the screen with the fixture, reads the accessibility text from `strings_water.xml`, and clicks Log water.

Other ways. Add `ui-test-junit4` and `AndroidJUnitRunner`. That adds a dependency. Assert the screen from `testDebugUnitTest` only. That run does not use an emulator.
