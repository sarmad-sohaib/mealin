# 048 Android settings

Task 031a. The work log is `docs/work/048-android-settings.md`.

The Android settings screen renders `SettingsState` and sends `SettingsIntent`. The oz on the state is the water unit. The screen shows that code and the language code through `strings_settings.xml`. It does not convert millilitres. Kotlin does not map a language code to a sentence. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/examples/android-log-water.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-06-settings-screen-shows-the-water-unit-code.md`.

## Committed

- `9f8235c` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `612e751` Owns now includes the settings `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 023a put `HomeScreenActivity`.
- `49f07a4` The screen shows `waterUnit` and `languageCode` through resources that add no sentence. The water unit control sends `SettingsIntent.SetWaterUnit` with the water unit already on the state. Regenerated `docs/decisions/INDEX.md`.
- `30c947f` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/settings/SettingsScreenTest.kt`. No screen in that commit.
- `4cf09c0` The screen, `strings_settings.xml`, the debug host activity, the debug manifest entry, and the settings route in `MealNavHost`.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin` failed on `30c947f`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `SettingsScreenActivity`, `SettingsScreenLaunch`, `settings_water_unit`, and `settings_language`. BUILD FAILED in 20s.

`./gradlew :androidApp:testDebugUnitTest` is green on `4cf09c0`. BUILD SUCCESSFUL in 3s. `SharedUICommonTest` has 1 test, 0 failures.

`./gradlew :androidApp:assembleDebug` is green on `4cf09c0`. BUILD SUCCESSFUL in 4s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest` is green on `4cf09c0`. BUILD SUCCESSFUL in 29s. The runner printed `Starting 6 tests on MealIn_Unlocked(AVD) - 16` and `Finished 6 tests on MealIn_Unlocked(AVD) - 16`. 6 tests, 0 failures. The result file recorded `SettingsScreenTest.showsOzAndSendsWaterUnitIntent` at 2.041 seconds. `FoodScreenTest.showsBananaCaloriesAndSendsLogIntent`, `HomeScreenTest.showsEatenBurnedRemainingAndSendsDayAndMealShortcut`, `OnboardingScreenTest.showsFinishedBudgetAndSendsNextIntent`, `RecipeScreenTest.showsListTitleSendsFilterIntentAndShowsDetailTitle`, and `WaterScreenTest.showsConsumedMillilitresAndSendsLogIntent` passed.

## Device

`device_open` for host `local` and device `emulator-5554` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. The Gradle test above ran on that emulator.

After the test, `agent-device open com.sarmad.mealin --activity com.sarmad.mealin.settings.SettingsScreenActivity --relaunch` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` The next step was to wait. `open com.sarmad.mealin --activity com.sarmad.mealin.settings.SettingsScreenActivity --relaunch --wait 90000` waited and failed again: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: Waited 90011ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` This session did not reuse or close `t3-ab3923932798ebbda2c1de19`. `device_screenshot` for `emulator-5554` showed the launcher. The settings screen had already been shown by `SettingsScreenTest` on `MealIn_Unlocked`. No Firebase App Distribution. No TestFlight.

## Local choices

### The resource text is the code, with no added sentence

Why. The task says the state says oz, and that oz is the water unit. The task and `SettingsFragment` do not write a water-unit sentence. `SettingsFragment` places a value with `getString(R.string.only_string_value, ...)`, and that resource is `%1$s`. `settings_water_unit` and `settings_language` use that format. With water unit oz the text is `oz`. With language code en the text is `en`. Kotlin does not contain `English`, `Spanish`, or `oz`.

Other ways. Copy `Water Unit` from the water tracker strings. That sentence is not in the task or `SettingsFragment`. Map `es` to a sentence in Kotlin. The strings decision forbids that.

### The fixture language is en, and the other fields are the seeded profile

Why. The task names oz and does not name the language on that state. `SettingsStoreTest.waterUnitIntentSetsOzAndTheNextStateReadsOz` leaves `languageCode` `en`, `weightUnit` `lb`, `heightUnit` `cm`, `heightCm` 180, `ageYears` 30, `gender` `MALE`, and `activityLevel` `MOSTLY_SEATED`. The screen shows the water unit and the language code. It does not show the other fields.

Other ways. Use language code `es` from the language intent test. That state still has water unit `ml`, not oz. Leave `languageCode` null. The outcome says the screen shows the language from state.

### The water unit control sends the code already on the state

Why. `SettingsIntent.SetWaterUnit` is the unit intent. The water unit on the fixture is oz. The control sends that code. A null water unit sends nothing, so the screen does not invent oz.

Other ways. Send `kg` or `ft`. Those are the weight and height codes in the store test. Toggle oz to ml. The task does not name a second water unit for the tap.

### The route uses a repository that returns no profile

Why. `SettingsStore` takes `SettingsRepository`. androidApp has no SQLite driver, and this task does not add one. A missing profile reads null codes, which `SettingsStoreTest.missingProfileReadsZeroHeightAndNullCodes` already states. The UI test uses the debug host and the fixture. It does not use this repository. Water stays the start route.

Other ways. Seed oz inside `ClosedSettingsRepository`. That invents a stored profile. Open `SqlDelightSettingsRepository`. That needs a driver this task does not add.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `SettingsScreenTest` opens `SettingsScreenActivity` with water unit oz and language code en, and the click reads `SettingsIntent.SetWaterUnit`.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 023a keeps `HomeScreenActivity` out of the release app. The debug manifest registers `SettingsScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `HomeScreenActivity`. That edits the home package.
