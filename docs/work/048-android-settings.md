# 048 Android settings

Task 031a. The work log is `docs/work/048-android-settings.md`.

The Android settings screen renders `SettingsState` and sends `SettingsIntent`. The oz on the state is the water unit. The screen shows that code and the language code through `strings_settings.xml`. It does not convert millilitres. Kotlin does not map a language code to a sentence. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/examples/android-log-water.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

Status stays In progress.
