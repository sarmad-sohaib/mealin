# 042 Android home

Task 023a. The work log is `docs/work/042-android-home.md`. `docs/work/041-lets-go-chunk.md` is not in this checkout.

The Android home screen renders `HomeDayState` and sends `HomeDayIntent`. Eaten, burned, and remaining are printed from that state. The screen does not subtract calories and does not add burned into remaining. Breakfast, lunch, dinner, snacks, and water come from that same state. Copy is in `strings_home.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-05-home-day-reads-through-ports.md`.

## Committed

- `0709327` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `b61b1a8` Owns now includes the home `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 028a put `RecipeScreenActivity`.

The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/home/HomeScreenTest.kt`. No screen in that commit.

Status stays In progress.
