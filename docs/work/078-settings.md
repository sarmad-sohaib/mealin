# 078 Settings

Task 049. From Today, settings opens personal info, language, height unit, weight unit, water settings, weight settings, and dark mode. A unit, the language code, and the theme stay after a restart, and the screen that uses each one shows it.

## Committed

- `fd965cf` The decision. The hub keeps the Settings title. Theme is `light` or `dark` in app preferences. There is no new migration.
- `c75f8fd` The failing journeys. Today still opened a settings title and no destinations in that commit.
- `a2bd4ec` The seven destinations. The journey sets language `es`, height `ft`, weight `kg`, water `oz`, and theme `dark`. Personal info still shows height `0`.

## Checks

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 3m 42s. The runner printed `Starting 33 tests` and `Finished 33 tests` on Pixel 6a - 17. The build exited 0.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 33 tests, 0 failures, 918.629 seconds.

The Pixel suite was still running when the iPhone scheme started. It finished first. The iPhone scheme then ran to the end.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The hub title stays Settings, on `today-page-settings` and `todayPageSettings`, and Back stays `today-back` and `todayBack`, so the Today journey still returns from that page.

Personal info shows the stored gender, age, height in centimetres, and height unit. It does not edit them. Language choices are `en` and `es`. Height choices are `cm` and `ft`. Weight choices are `lb` and `kg`. Water choices are `ml` and `oz`. The screen sends those codes. It does not convert a stored number and it does not change the process locale.

Water settings shows the stored goal in millilitres. `InstalledSettings` opens its own `WaterStore` when the page opens. Today's water store is created before the guest row exists, so its goal is still 0. The container editor stays on the water tracker.

Weight settings shows the stored unit, the current pounds, and the target pounds. The goal pages stay on Progress.

Dark mode is `light` or `dark`. Android stores it in `mealin_settings`. iOS stores it in `UserDefaults` under `settings_theme`. The default is `light`. Today shows that code and uses a dark green scheme when it is `dark`. There is no theme column and no migration.

`TodayBoard`, `StartRoute`, and both `StartScreen` files pass the databases in. Those files are outside Owns. The decision names them. Copy is in `strings_settings.xml` and the settings keys of `Localizable.strings`. The fixture `SettingsScreen` is unchanged.
