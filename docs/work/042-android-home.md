# 042 Android home

Task 023a. The work log is `docs/work/042-android-home.md`. `docs/work/041-lets-go-chunk.md` is not in this checkout.

The Android home screen renders `HomeDayState` and sends `HomeDayIntent`. Eaten, burned, and remaining are printed from that state. The screen does not subtract calories and does not add burned into remaining. Breakfast, lunch, dinner, snacks, and water come from that same state. Copy is in `strings_home.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-05-home-day-reads-through-ports.md`.

## Committed

- `0709327` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `b61b1a8` Owns now includes the home `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 028a put `RecipeScreenActivity`.

- `705dad1` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/home/HomeScreenTest.kt`. No screen in that commit.
- `bf53fe8` The screen, `strings_home.xml`, the debug host activity, the debug manifest entry, and the home route in `MealNavHost`.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin --offline` failed on `705dad1`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `HomeScreenActivity`, `HomeScreenLaunch`, `home_eaten`, `home_burned`, `home_remaining`, `home_breakfast`, `home_lunch`, `home_dinner`, `home_snacks`, `home_water`, and `home_show_day`. BUILD FAILED in 12s.

`./gradlew :androidApp:testDebugUnitTest` is green. BUILD SUCCESSFUL in 11s. `SharedUICommonTest` has 1 test, 0 failures.

`./gradlew :androidApp:assembleDebug` is green. BUILD SUCCESSFUL in 4s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest` is green. The run after the screen citation comment is BUILD SUCCESSFUL in 42s. The runner printed `Starting 5 tests on MealIn_Unlocked(AVD) - 16` and `Finished 5 tests on MealIn_Unlocked(AVD) - 16`. 5 tests, 0 failures. The first run's result file recorded `HomeScreenTest.showsEatenBurnedRemainingAndSendsDayAndMealShortcut` at 7.516 seconds. `FoodScreenTest.showsBananaCaloriesAndSendsLogIntent`, `OnboardingScreenTest.showsFinishedBudgetAndSendsNextIntent`, `RecipeScreenTest.showsListTitleSendsFilterIntentAndShowsDetailTitle`, and `WaterScreenTest.showsConsumedMillilitresAndSendsLogIntent` passed.

## Device

`device_open` for host `local` and device `emulator-5554` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. The Gradle test above ran on that emulator.

After the test, `agent-device open com.sarmad.mealin --activity com.sarmad.mealin.home.HomeScreenActivity --relaunch` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched.` The next step was to wait. `open com.sarmad.mealin --activity com.sarmad.mealin.home.HomeScreenActivity --relaunch --wait 90000` waited and failed again: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: Waited 90005ms for this device and it stayed busy.` This session did not reuse or close `t3-ab3923932798ebbda2c1de19`. `device_screenshot` for `emulator-5554` showed the launcher. The home screen had already been shown by `HomeScreenTest` on `MealIn_Unlocked`. No Firebase App Distribution. No TestFlight.

## Local choices

### The other HomeDayState fields in the fixture are 0

Why. The task gives eaten 100, burned 40, and remaining 0. It does not give numbers for date, breakfast, lunch, dinner, snacks, waterMillilitres, or the macro gram budgets. The test sets those fields to 0. It does not invent meal totals. The screen prints breakfast, lunch, dinner, snacks, and waterMillilitres from that state. It does not show the macro gram budgets.

Other ways. Copy the meal totals from `HomeDayStoreTest` (breakfast 200, lunch 300, dinner 400, snacks 600). Those numbers are a different fixture. Leave the fields off the screen. The task says to show them.

### The screen prints eaten, burned, and remaining from the state

Why. `HomeDayState` already stores those three numbers. The screen prints `state.eaten`, `state.burned`, and `state.remaining` through `strings_home.xml`. It does not subtract calories and it does not add burned into remaining. The labels are Eaten, Burned, and Remaining so the remaining 0 is a different text from the other zeros.

Other ways. Show the bare integers. Remaining 0 would be the same text as breakfast 0, lunch 0, dinner 0, and snacks 0. Subtract on the screen. The store already did that, and the apps do not subtract.

### The day control sends ShowDay for the date already on the state

Why. `HomeDayIntent` has `ShowDay` and no other intent. The only date on the screen is `state.date`. The task gives no other date, so the control sends `HomeDayIntent.ShowDay(date = state.date)`. The fixture date is 0. The test reads that intent. The screen does not compute a next day.

Other ways. Hardcode the next day from `HomeDayStoreTest`, 6 December 2026. That number is not this task's fixture. Add a new intent. That edits `sharedLogic`.

### The meal shortcuts record breakfast, lunch, dinner, and snack

Why. `HomeFragment.navigateToMealDetails` is called with `"breakfast"`, `"lunch"`, `"dinner"`, and `"snack"`. The snacks control passes `"snack"`. `HomeDayIntent` has no meal-shortcut intent, so the screen records that string through `onMealShortcut`. The visible labels are Breakfast, Lunch, Dinner, and Snacks. The test reads the recorded strings.

Other ways. Record `"snacks"` for the snacks control. The legacy call passes `"snack"`. Add a meal-shortcut intent on `HomeDayIntent`. That edits `sharedLogic`.

### The home route builds HomeDayStore from ports that already exist

Why. `HomeDayStore` is constructed only in tests today. Its constructor takes `DayMeals`, `WaterRepository`, `DayBudget`, `DayBurn`, and `Clock`. `ZeroDayBurn` and `Clock.System` already exist. `ClosedWaterRepository` already exists in `MealNavHost`. `DayMeals` and `DayBudget` have no production class, so the route uses private closed implementations that return 0, the same shape as `ClosedWaterRepository`. No production host or base URL is written for this store. The UI test uses the debug host and the fixture state. It does not use this store. Water stays the start route.

Other ways. Construct `ActivityDayBurn` with a user database. No production database open is written for this screen, and that would be a new call site outside the existing ports. Pass `AppGraph` from `MainActivity`. That edits a file outside Owns.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `HomeScreenTest` opens `HomeScreenActivity` with eaten 100, burned 40, and remaining 0, clicks Show day, and reads the four meal-type strings.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 028a keeps `RecipeScreenActivity` out of the release app. The debug manifest registers `HomeScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `RecipeScreenActivity`. That edits the recipes package.

