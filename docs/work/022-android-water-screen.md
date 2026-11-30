# 015 Android water screen

Task 015. The work log is `docs/work/022-android-water-screen.md`. `docs/work/021-lets-go-chunk.md` was not edited.

The Android water screen renders `WaterState` and sends `WaterIntent`. Copy is in `strings_water.xml`. The screen does not add millilitres. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- `39f1720` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `9b7728c` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/water/WaterScreenTest.kt`. No screen in that commit.
- `7390d3d` The screen, `strings_water.xml`, `MealNavHost`, the `MainActivity` `setContent` call, and `docs/examples/android-log-water.md`.

Status stays In progress.

## Checks

`./gradlew :androidApp:connectedDebugAndroidTest` failed on the UI test commit before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `water_consumed`, `water_goal`, `water_remaining`, `water_log`, and `WaterScreen`. The `intent` lambda could not be inferred because `WaterScreen` does not exist. BUILD FAILED in 28s.

On `7390d3d`, `./gradlew :androidApp:testDebugUnitTest` and `./gradlew :androidApp:assembleDebug` are green. A later run reported both UP-TO-DATE.

`./gradlew :androidApp:connectedDebugAndroidTest` on emulator-5554 (`Medium_Phone_API_36.1`) did not finish. The runner printed `mkdir: '/sdcard/Android': No such file or directory` for `/sdcard/Android/media/com.sarmad.mealin/additional_test_output`, then stayed on `:androidApp:connectedDebugAndroidTest`. That run was stopped. It is not green.

## Device

`device_open` is on host `local`, device `emulator-5554`, name `Medium_Phone_API_36.1`. The screenshot is a black screen with the gesture bar. `dumpsys user` says `State: RUNNING_LOCKED`. Lock settings say `CredentialType: PIN`. The app's user record has `ceDataInode=0`.

`agent-device open com.sarmad.mealin --activity com.sarmad.mealin/.MainActivity --relaunch --debug` failed. Quoted stdout: `Error type 3` and `Error: Activity class {com.sarmad.mealin/com.sarmad.mealin.MainActivity} does not exist.` `pm path` and `dumpsys package` still list `com.sarmad.mealin/.MainActivity`. The class is in `classes11.dex`. The activity start result in logcat is `-92` (`START_CLASS_NOT_FOUND`), which matches a normal app while the user is locked.

`locksettings set-disabled true`, `wm dismiss-keyguard`, and menu key 82 left the user `RUNNING_LOCKED`. A PIN request timed out. The snapshot helper cannot start a session while the user is locked, so it cannot swipe the lock screen. The task stays In progress.

## Local choices

### The host constructs WaterStore with a repository that returns no rows

Why. `WaterScreen` only draws `WaterState` and sends `WaterIntent`. `MealNavHost` is what calls `WaterStore`. androidApp has no SQLite driver, and this task does not add a dependency or edit `gradle/libs.versions.toml`. `SqlDelightWaterRepository.goalMillilitres` returns 0, and `ClosedWaterRepository` does too. It does not add container sizes. The UI test does not use it. The fixture state already has consumed 1300, goal 1750, and remaining 640.

Other ways. Add `androidx.sqlite:sqlite-bundled` to androidApp and open `WaterDatabase`. That is a new dependency. Leave `setContent` on the greeting until a later task opens the user database. The device would not show this screen.

### The UI test is an instrumentation under androidTest

Why. `connectedDebugAndroidTest` has to run on an emulator. Compose UI test and Espresso are not on the androidApp classpath, and this task does not add a dependency. `WaterScreenTest` starts the screen with the fixture, reads the accessibility text from `strings_water.xml`, and clicks Log water.

Other ways. Add `ui-test-junit4` and `AndroidJUnitRunner`. That adds a dependency. Assert the screen from `testDebugUnitTest` only. That run does not use an emulator.

### The live host shows whatever WaterState already says

Why. `ClosedWaterRepository.goalMillilitres` returns 0, the same as `SqlDelightWaterRepository` before a goal is stored. The screen prints that number. It does not substitute 2000 ml.

Other ways. Hardcode a goal in `MealNavHost`. The named decisions leave the goal on the state object.
