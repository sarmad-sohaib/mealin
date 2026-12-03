# 028 Android onboarding

Task 018. The work log is `docs/work/028-android-onboarding.md`. `docs/work/027-lets-go-chunk.md` was not edited.

The Android onboarding screen renders `OnboardingState` and sends `OnboardingIntent`. The finished state shows `calorieBudget` from that object. The screen does not call `calorieBudget`. Copy is in `strings_onboarding.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- `8178fab` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `3acd59c` Owns now includes the onboarding `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 015 put `WaterScreenActivity`.
- `8789275` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/onboarding/OnboardingScreenTest.kt`. No screen in that commit.
- `f429125` `MealNavHost` shows one named route. Water stays the start route. There is no navigation library.
- `67894da` The screen, `strings_onboarding.xml`, the debug host activity, the debug manifest entry, and the onboarding route in `MealNavHost`.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin --offline` failed on `8789275`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `OnboardingScreenActivity`, `OnboardingScreenLaunch`, `onboarding_budget`, and `onboarding_next`. BUILD FAILED in 2m 12s.

`./gradlew :androidApp:testDebugUnitTest :androidApp:assembleDebug --offline` is green on `67894da`. BUILD SUCCESSFUL in 47s. `testDebugUnitTest` was UP-TO-DATE. `SharedUICommonTest` has 1 test, 0 failures. `assembleDebug` ran.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green on `67894da`. BUILD SUCCESSFUL in 3m 19s. The runner printed `Starting 2 tests on MealIn_Unlocked(AVD) - 16` and `Finished 2 tests on MealIn_Unlocked(AVD) - 16`. 2 tests, 0 failures. `OnboardingScreenTest.showsFinishedBudgetAndSendsNextIntent` passed. `WaterScreenTest.showsConsumedMillilitresAndSendsLogIntent` passed.

## Device

`device_open` for host `local` and device `MealIn_Unlocked` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. The Gradle test above ran on that emulator.

After the test, `agent-device open com.sarmad.mealin --relaunch` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-bc16e50c8d73ec68c18e4d1f".` The next step was to wait. `open com.sarmad.mealin --relaunch --wait 90000` waited on `Medium Phone API 36.1`, held by that same session, and failed again: `Waited 90075ms for this device and it stayed busy.` This session did not reuse or close `t3-bc16e50c8d73ec68c18e4d1f`. `device_screenshot` for `emulator-5554` failed: `The device hub could not complete the request.` The UI test still ran through the Gradle runner on `MealIn_Unlocked`. No Firebase App Distribution. No TestFlight.

## Local choices

### The finished step shows the budget already on the state

Why. The outcome says the finished state shows the budget the store already computed. The screen prints `calorieBudget` only when `step` is `Finished`. The string is `%1$d`, so the text is that integer. The next button sends `OnboardingIntent.Next`. The screen does not call `calorieBudget`.

Other ways. Always print the budget, including 0 on the gender step. The outcome names the finished state. Recompute the budget in the composable. That is the math the screen must not do.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `OnboardingScreenTest` opens `OnboardingScreenActivity` with a finished state whose budget is 1800. The click captures `OnboardingIntent.Next`.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 015 keeps `WaterScreenActivity` out of the release app. The debug manifest registers `OnboardingScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `WaterScreenActivity`. That edits the water package.

### Water stays the start route

Why. `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md` says `MealNavHost()` still shows water. `MainActivity` is outside Owns, so its `MealNavHost()` call stays. The onboarding route builds `OnboardingStore` with `ClosedOnboardingRepository` and `AppLocale(languageTag = Locale.getDefault().toLanguageTag())`. That language tag is the same value `AppGraph` uses. androidApp has no SQLite driver, and this task does not add one.

Other ways. Open `SqlDelightOnboardingRepository` from the host. That needs a driver this task does not add. Pass `AppGraph` from `MainActivity`. That edits a file outside Owns.

### The closed repository inserts nothing

Why. `ClosedWaterRepository` is the water shape. `profile()` returns null. `insertProfile` returns without writing. The UI test does not use this repository. The fixture budget is already 1800.

Other ways. Hardcode 1800 in `MealNavHost`. The named decisions leave the budget on the state object.
