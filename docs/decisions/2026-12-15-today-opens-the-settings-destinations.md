# Today opens the settings destinations

## Decision

Today's settings place opens the settings hub. The hub title stays Settings, on `today-page-settings` and `todayPageSettings`, and Back still uses `today-back` and `todayBack`. The hub opens personal info, language, height unit, weight unit, water settings, weight settings, and dark mode.

Personal info shows `gender`, `ageYears`, `heightCm`, and `heightUnit` from `SettingsState`. It does not edit them and does not convert centimetres.

Language shows `languageCode`. The choices are `en` and `es`. Choosing one sends `SettingsIntent.SetLanguage` with that code. The screen does not replace the process locale and does not turn the code into a language name.

Height unit shows `heightUnit`. The choices are `cm` and `ft`. Choosing one sends `SettingsIntent.SetHeightUnit`. Weight unit shows `weightUnit`. The choices are `lb` and `kg`. Choosing one sends `SettingsIntent.SetWeightUnit`. Neither screen converts a stored number.

Water settings shows `waterUnit` and `WaterState.goalMillilitres`. `InstalledSettings` opens its own `WaterStore` when the page opens, so the goal is the stored target, including a guest target written after Today was composed. The choices are `ml` and `oz`. Choosing one sends `SettingsIntent.SetWaterUnit`. The container editor stays on the water tracker. This page does not edit a container and does not convert millilitres.

Weight settings shows `weightUnit`, `currentWeightLb`, and `targetWeightLb`. A stored goal name is shown when it is present. The page does not convert pounds and does not open the goal pages. Those pages stay on Progress.

Dark mode is `light` or `dark`. It is not a column on `UserPreference`. This task owns no migration. Android stores it in the `mealin_settings` shared preferences under `theme`. iOS stores it in `UserDefaults` under `settings_theme`. The default is `light`. `-ResetSettingsTheme` clears the iOS value once per launch, on the first read. `clearInstalledTheme` clears the Android value and the in-memory value. Today and the hub show that code. A `dark` value uses a dark green scheme on Today, including the hub. A unit, the language code, and the theme code show on the hub and on the destination that uses them. A restart reads the same preference row and the same theme value.

`SettingsScreen` stays the fixture screen. The installed hub is `InstalledSettings`. `TodayBoard`, `StartScreen`, and `StartRoute` pass the installed databases into that hub. Those files are outside this task's Owns. Copy lives in `androidApp/src/main/res/values/strings_settings.xml` and in the settings keys of `iosApp/iosApp/Localizable.strings`.

## Why

Today already opens a settings title and does not open the seven destinations. The units and the language are already on `SettingsStore`. The user database has no theme column, and this task owns no migration. CaloSync stores the theme outside the profile row. The screen shows the stored codes. It does not convert a unit and it does not rename a language.

## Other ways

- Add a theme column on `UserPreference`. That is a migration, and this task owns none.
- Change the process locale when the language code changes. The other journeys read English labels, and the store test rejects a language name.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md`
- `docs/decisions/2026-12-06-ios-settings-shows-the-water-unit-code.md`
- `docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md`
- `docs/product-plan.md` step 049
- CalorieCounter `SettingsFragment`, read only. The destinations are personal info, language, height unit, weight unit, water tracker settings, weight settings, and the theme switch. Ads, reminders, and the premium card stay out.

## Supersedes

None.
