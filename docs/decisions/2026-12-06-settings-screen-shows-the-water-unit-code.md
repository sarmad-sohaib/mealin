# The settings screen shows the water unit code

## Decision

`SettingsScreen` shows `SettingsState.waterUnit` and `SettingsState.languageCode` through `strings_settings.xml`. `settings_water_unit` places the water unit code and adds no sentence. `settings_language` places the language code and adds no sentence. The water unit control sends `SettingsIntent.SetWaterUnit` with the water unit already on that state. A null water unit sends nothing. The screen does not convert millilitres. Kotlin does not map a language code to a sentence.

## Why

Task 031a says the state says oz, and that oz is the water unit. `SettingsIntent.SetWaterUnit` is the intent that stores the water unit code. `SettingsStoreTest` reads `oz` back as that code. The same test leaves the language code `en`. A language intent stores `es` and the state has no translated word. `docs/decisions/2026-11-27-strings-stay-in-the-apps.md` keeps user-visible copy in the app resources. The screen test can assert the resource text for oz and read the captured intent without unit math.

## Other ways

- Convert a stored millilitre amount into ounces in the composable, which is what `WaterTrackerSettingsFragment` does with `convertMlToOz`. The task says the test does not convert millilitres, and androidApp does not contain unit math.
- Set the language line from `Locale.displayName`, which is what `SettingsFragment` does. That name is not `SettingsState.languageCode`, and the sentence would live in Kotlin.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/examples/android-log-water.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/settings/SettingsStoreTest.kt`

## Supersedes

None.
