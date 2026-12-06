# 048 Android settings

Task 031a. The work log is `docs/work/048-android-settings.md`.

The Android settings screen renders `SettingsState` and sends `SettingsIntent`. The oz on the state is the water unit. The screen shows that code and the language code through `strings_settings.xml`. It does not convert millilitres. Kotlin does not map a language code to a sentence. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/examples/android-log-water.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md`.

## Committed

- `9f8235c` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `612e751` Owns now includes the settings `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 023a put `HomeScreenActivity`.

`docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md` records that the screen shows `waterUnit` and `languageCode` through resources that add no sentence, and that the water unit control sends `SettingsIntent.SetWaterUnit` with the water unit already on the state.

Status stays In progress.
