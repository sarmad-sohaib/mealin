# First launch is a start store

## Decision

A new install and a return visit are `StartStore` in `:sharedLogic`. The store takes `OnboardingRepository`, `GuestCalorieWriter`, `AppLocale`, a `Clock`, and an `io` dispatcher in its constructor. It does not import a SQLDelight implementation. Android and iOS draw `StartState` and send `StartIntent`. They do not add calorie steps, pick the band, or write the database.

`OnboardingRepository.profile()` decides the first step. A null profile is Splash. A profile is Today, and `calorieTarget` is that profile's stored `calorieBudget`. Splash is the logo. The screen then sends `ContinueFromSplash`. There is no language step. Intro has Start now and Continue as a guest. Start now moves to Part 1 and stops. The profile screen is task 035, so this store does not leave Part 1. Continue as a guest moves to the guest step.

The guest target starts at 1800. Low is 1800, Medium is 2200, and High is 2400. `AdjustCalories` accepts a delta of 100 or -100 and keeps the result from 1200 through 6000. Any other delta does nothing. The band is Losing through 2199, Maintaining from 2200 through 2399, and Gaining from 2400. The highlighted preset is Low at 1800 and below, Medium from 2200 through 2399, High from 2400 up, and none between those. The screen shows the band code with its own sentence. The store does not return that sentence.

`ConfirmGuest` calls `GuestCalorieWriter.insertGuest` on the `io` dispatcher, then moves to Today. The writer stores the chosen budget. It also stores the CaloSync guest defaults that already have values: gender `MALE`, weight unit `lb`, water unit `ml`, height unit `cm`, water target 2000 millilitres, and target weight 0. `UserProfile` cannot store a null age, height, or activity level, and the guest path does not collect them, so those three are 0, 0, and an empty string. The language code is the `AppLocale` passed in. The same budget is written on `WeightGoal`, with a null goal, a null activity level, and target weight 0. No weight log row is written. A second confirm does not insert again.

The splash logo stays up for 1.6 seconds so the opening is visible, then the screen sends `ContinueFromSplash`. That beat is not an ad timer and it does not wait on the network. On Android it runs off the UI dispatcher, so a Compose test clock does not skip the logo. The wait starts once the main thread can draw the logo, so a cold start does not spend the beat before the first frame. An iOS UI-test launch sets `MEALIN_UI_TEST`. That launch still waits 1.6 seconds, and the wait starts when the test reads the splash, because the runner spends longer than 1.6 seconds attaching. The same launch turns view animations off so a tap lands on the settled screen. A normal launch starts the wait when the logo appears and keeps the step animation. Reduced motion uses a short fade for the step change. The beat stays, because the logo still has to be on screen.

The guest weight goal stores a null goal, a null activity level, and a null target date. The Android driver passes those null bindings through to SQLite. Guest activity on the profile is an empty string. The iOS driver binds that empty string as a zero-length value.

The installed app no longer starts on Water. One screen is still visible, and there is still no navigation library. `MealNavHost` reads `mealRoute`. The value `water` is the first screen, and a later tap replaces it. iOS `-OpenWater` and `-WaterFixture` do the same. A product launch does not pass those. `-FreshInstall` deletes `user.db` and `water.db` before the databases open, so a journey can show a new install on a simulator that already saved a guest.

Copy for these screens lives in `androidApp/src/main/res/values/strings_start.xml` and in the start keys of `iosApp/iosApp/Localizable.strings`. The store and its test live in `sharedLogic`. `iosApp/iosApp/iOSApp.swift` only gains the fresh-install delete and passes the existing `io` dispatcher into `MealNav`.

## Why

The product path starts on the splash logo, and a guest calorie target is the number the person picked. `OnboardingStore.finish` computes a different budget from a full body profile and will not store this target. The range, the band, and the write are one rule, so they belong in one store and in `commonTest`. The apps already own the sentences and the widgets.

## Other ways

- Clamp the target and choose the band in Compose and again in Swift. The range would exist twice, and the apps would own a calorie rule.
- Add guest intents to `OnboardingStore`. That store's finish writes a calculated budget from age, height, and weight. The guest number is not that budget, and the profile screen is a later task.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-constructor-injection.md`
- `docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md`. Age, height, and activity are non-null columns.
- `docs/calosync-onboarding.md`. Guest presets, the 100 step, the 1200 to 6000 range, the three bands, target weight 0, and no weight log.
- CalorieCounter `User()` defaults gender to `MALE`. `UserPreferences()` defaults water to 2000, weight to `lb`, water unit to `ml`, and height to `cm`. Guest age and height are left unset there.

## Supersedes

None.
