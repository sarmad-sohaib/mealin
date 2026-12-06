# 054 Android camera

Task 030a. The work log is `docs/work/054-android-camera.md`. `docs/work/053-lets-go-chunk.md` was not edited.

The Android camera screen renders recognizer state and sends a describe intent. The food name is `combined_food_name` from the recognizer result. The test does not parse JSON and it does not recompute calories. It does not open a camera device. Copy is in `strings_camera.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`, `docs/examples/android-log-water.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`.

## Committed

- `1aaea5b` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.

The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 029a put `BookmarkScreenActivity`. This commit adds those paths to Owns before the test.

Status stays In progress.
