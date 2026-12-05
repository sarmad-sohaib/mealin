# 039 Android recipes

Task 028a. The work log is `docs/work/039-android-recipes.md`. `docs/work/037-lets-go-chunk.md` was not edited.

The Android recipe screen renders `RecipeState` and sends `RecipeIntent`. A list state shows one title. A filter control sends `RecipeIntent.LoadFilters`. A detail state shows that title. The test uses a fake store state. It does not parse JSON and it does not bookmark. Copy is in `strings_recipes.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- `edce341` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `ab05790` Owns now includes the recipe `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 015 put `WaterScreenActivity`.

The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/recipes/RecipeScreenTest.kt`. No screen in that commit.

Status stays In progress.
