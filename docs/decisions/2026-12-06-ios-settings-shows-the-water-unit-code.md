# The iOS settings screen shows the water unit code

## Decision

The iOS settings screen renders `SettingsState`. `settings_weight_unit`, `settings_water_unit`, `settings_height_unit`, and `settings_language` place `weightUnit`, `waterUnit`, `heightUnit`, and `languageCode` and add no sentence. `settings_height`, `settings_age`, `settings_gender`, and `settings_activity` place `heightCm`, `ageYears`, `gender`, and `activityLevel` and add no sentence. The screen does not convert millilitres and does not turn stored centimetres into feet. Swift does not map a language code to a language name.

The fixture is the state `SettingsStoreTest` reads after `SettingsIntent.SetWaterUnit(unit = "oz")`: water unit `oz`, weight unit `lb`, height unit `cm`, language code `en`, height 180, age 30, gender `MALE`, and activity level `MOSTLY_SEATED`. While `-SettingsFixture` is set, `SettingsRepository.profile()` returns that profile, the view shows `store.state`, and the water unit control sends `SettingsIntent.SetWaterUnit` with the water unit already on that state. A null water unit sends nothing. The recorded line is `SetWaterUnit oz`.

## Why

Task 031a says the state says oz, and that oz is the water unit. `SettingsIntent.SetWaterUnit` is the intent that stores the water unit code. `SettingsStoreTest` reads `oz` back as that code and still reads `lb`, `cm`, `en`, and height 180. The seeded profile's age is 30, gender is `MALE`, and activity level is `MOSTLY_SEATED`, and that intent does not change them. A language intent stores `es` and the state has no translated word. `docs/decisions/2026-11-27-strings-stay-in-the-apps.md` keeps user-visible copy in `Localizable.strings`. The screen test can assert the resource text for oz and read the captured intent without unit math.

## Other ways

- Convert a stored millilitre amount into ounces in Swift, which is what `WaterTrackerSettingsFragment` does with `convertMlToOz`. The task says the test does not convert millilitres, and `iosApp` does not contain unit math.
- Set the language line from the locale display name, which is what `SettingsFragment` does with `currentLocale.displayName`. That name is not `SettingsState.languageCode`, and the store test rejects `Spanish`, `español`, and `Espanol`.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/examples/ios-log-water.md`
- `sharedLogic/src/commonTest/kotlin/com/sarmad/mealin/settings/SettingsStoreTest.kt`

## Supersedes

None.
