# 028 Android onboarding

Task 018. The work log is `docs/work/028-android-onboarding.md`. `docs/work/027-lets-go-chunk.md` was not edited.

The Android onboarding screen renders `OnboardingState` and sends `OnboardingIntent`. The finished state shows `calorieBudget` from that object. The screen does not call `calorieBudget`. Copy is in `strings_onboarding.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- `8178fab` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.

The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 015 put `WaterScreenActivity`. This commit adds those paths to Owns before the test.

Status stays In progress.
