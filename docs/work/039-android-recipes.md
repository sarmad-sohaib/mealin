# 039 Android recipes

Task 028a. The work log is `docs/work/039-android-recipes.md`. `docs/work/037-lets-go-chunk.md` was not edited.

The Android recipe screen renders `RecipeState` and sends `RecipeIntent`. A list state shows one title. A filter control sends `RecipeIntent.LoadFilters`. A detail state shows that title. The test uses a fake store state. It does not parse JSON and it does not bookmark. Copy is in `strings_recipes.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

- `edce341` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `ab05790` Owns now includes the recipe `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 015 put `WaterScreenActivity`.
- `aad8e0e` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/recipes/RecipeScreenTest.kt`. No screen in that commit.
- `a853ee8` The screen, `strings_recipes.xml`, the debug host activity, the debug manifest entry, and the recipe route in `MealNavHost`.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin` failed on `aad8e0e`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `RecipeScreenActivity`, `RecipeScreenLaunch`, and `recipes_load_filters`. BUILD FAILED in 27s.

`./gradlew :androidApp:testDebugUnitTest` is green on `a853ee8`. BUILD SUCCESSFUL in 4s. `SharedUICommonTest` has 1 test, 0 failures.

`./gradlew :androidApp:assembleDebug` is green on `a853ee8`. BUILD SUCCESSFUL in 5s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest` is green on `a853ee8`. BUILD SUCCESSFUL in 39s. The runner printed `Starting 4 tests on MealIn_Unlocked(AVD) - 16` and `Finished 4 tests on MealIn_Unlocked(AVD) - 16`. 4 tests, 0 failures. `RecipeScreenTest.showsListTitleSendsFilterIntentAndShowsDetailTitle` passed. `FoodScreenTest.showsBananaCaloriesAndSendsLogIntent` passed. `OnboardingScreenTest.showsFinishedBudgetAndSendsNextIntent` passed. `WaterScreenTest.showsConsumedMillilitresAndSendsLogIntent` passed.

## Device

`device_open` for host `local` and device `emulator-5554` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. The Gradle test above ran on that emulator.

After the test, `agent-device open com.sarmad.mealin --activity com.sarmad.mealin.recipes.RecipeScreenActivity --relaunch` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched.` The next step was to wait. `open com.sarmad.mealin --activity com.sarmad.mealin.recipes.RecipeScreenActivity --relaunch --wait 90000` waited and failed again: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: Waited 90019ms for this device and it stayed busy.` This session did not reuse or close `t3-ab3923932798ebbda2c1de19`. `device_screenshot` for `emulator-5554` showed the launcher. The recipe screen had already been shown by `RecipeScreenTest` on `MealIn_Unlocked`. No Firebase App Distribution. No TestFlight.

## Local choices

### The list title and the detail title are the text already on the state

Why. `RecipeState.list` holds the page and `RecipeState.detail` holds the detail. The screen prints `recipe.title` and `detail.title`. The list fixture is one recipe titled Oat bowl, the title in `RecipeStoreTest`. The detail state uses that same title. The screen does not read `calories` and does not compute a calorie value.

Other ways. Print `RecipeSummary.calories` beside the title. The Done when list asks for the title, and a formatted calorie would be a second string. Show ingredients and procedures. Those fields are on the detail, and the test does not read them.

### The filter control sends LoadFilters

Why. `RecipeIntent.LoadFilters` is the filter intent. The button copy is `Load filters`, the same shape as `Log water` in `strings_water.xml`. The click is what the test captures. The test builds the oat fixture as Kotlin objects. It does not parse JSON and it does not bookmark. `RecipeIntent` has no bookmark intent.

Other ways. Send `LoadList` with a `RecipeQuery`. That is the browse intent, and the query values would be chosen in the composable. Send `LoadDetail` from the row. The detail title is already on the state the test sets.

### The host activity observes the launch state

Why. The test shows a list state, captures the filter intent, then replaces that state with a detail state. `WaterScreenActivity` reads its launch state once. This host keeps the state in `mutableStateOf`, so the second state recomposes in the same activity. The list state has one recipe and no detail, so one title node. The detail state has that title and no list, so one title node.

Other ways. Put the list and the detail on one `RecipeState`. The same title would be two nodes. Recreate the activity for the detail state. That is a second launch of the same host.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `RecipeScreenTest` opens `RecipeScreenActivity` with the oat list, clicks Load filters, then shows the oat detail title.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 015 keeps `WaterScreenActivity` out of the release app. The debug manifest registers `RecipeScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `WaterScreenActivity`. That edits the water package.

### Water stays the start route

Why. `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md` says `MealNavHost()` still shows water. `MainActivity` is outside Owns, so its `MealNavHost()` call stays. The recipe route builds `RecipeStore` with `https://example.test` and `mealHttpClient(androidHttpEngine())`. No production host is written down. The store tests already pass that host. The UI test does not use this store. The fixture titles are already on the state.

Other ways. Pass `AppGraph` from `MainActivity`. That edits a file outside Owns, and `AppGraph` still has no recipe host. A hand-rolled engine that never connects. That is a second HTTP client beside `mealHttpClient`.

