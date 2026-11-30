# 015 Android water screen

Task 015. The work log is `docs/work/022-android-water-screen.md`. `docs/work/021-lets-go-chunk.md` was not edited.

The Android water screen renders `WaterState` and sends `WaterIntent`. Copy is in `strings_water.xml`. The screen does not add millilitres. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
