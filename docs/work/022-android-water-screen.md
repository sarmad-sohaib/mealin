# 015 Android water screen

Task 015. The work log is `docs/work/022-android-water-screen.md`. `docs/work/021-lets-go-chunk.md` was not edited.

The Android water screen renders `WaterState` and sends `WaterIntent`. Copy is in `strings_water.xml`. The screen does not add millilitres. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/water/WaterScreenTest.kt`. No screen in that commit.

## Checks

`./gradlew :androidApp:connectedDebugAndroidTest` failed on the UI test commit before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `water_consumed`, `water_goal`, `water_remaining`, `water_log`, and `WaterScreen`. The `intent` lambda could not be inferred because `WaterScreen` does not exist. BUILD FAILED in 28s.
