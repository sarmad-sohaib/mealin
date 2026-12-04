# 032 Android food search

Task 021. The work log is `docs/work/032-android-food-search.md`. `docs/work/031-lets-go-chunk.md` was not edited.

The Android food screen renders `FoodLogState` and sends `FoodLogIntent`. A search row shows the hit name. The row's calories come from state. The screen does not call `getCalculatedCalories`. Copy is in `strings_food.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- `9e3deb5` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.

The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 015 put `WaterScreenActivity`. This commit adds those paths to Owns before the test.

Status stays In progress.
