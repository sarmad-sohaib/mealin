# 051 Android bookmarks

Task 029a. The work log is `docs/work/051-android-bookmarks.md`. `docs/work/050-lets-go-chunk.md` was not edited.

The Android bookmark screen renders `BookmarkState` and sends `BookmarkIntent`. The stub title is shown as soon as the opened bookmark is on the state. Image, time, and calories are shown when that bookmark is replaced. The test sends `BookmarkIntent.Bookmark`. It does not parse recipe JSON and it does not recompute calories. Copy is in `strings_bookmark.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/examples/android-log-water.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md`.

## Committed

- `1c2f50f` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `d45cd38` Owns now includes the bookmark `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 031a put `SettingsScreenActivity`.
- `305ea4e` The screen shows `opened.title`, then `imageUrl`, `time`, and `calories` through resources. The control sends `BookmarkIntent.Bookmark` with the id and title already on that bookmark. Regenerated `docs/decisions/INDEX.md`.
- `e46d33f` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/bookmark/BookmarkScreenTest.kt`. No screen in that commit.
- `40a4a8d` The absence check uses `onAllNodesWithText` and `assertCountEquals(0)`. Still no screen.
- `8a92b6d` The screen, `strings_bookmark.xml`, the debug host activity, the debug manifest entry, and the bookmark route in `MealNavHost`.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin --offline` failed on `e46d33f`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `assertDoesNotExist`, `BookmarkScreenActivity`, `BookmarkScreenLaunch`, `bookmark_title`, `bookmark_image`, `bookmark_time`, `bookmark_calories`, and `bookmark_action`. BUILD FAILED in 13s.

`assertDoesNotExist` is not in this project's Compose UI test library. `40a4a8d` counts absent text with `onAllNodesWithText` and `assertCountEquals(0)`. `./gradlew :androidApp:compileDebugAndroidTestKotlin --offline` failed again on `40a4a8d`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `BookmarkScreenActivity`, `BookmarkScreenLaunch`, `bookmark_title`, `bookmark_image`, `bookmark_time`, `bookmark_calories`, and `bookmark_action`. BUILD FAILED in 20s.

`./gradlew :androidApp:testDebugUnitTest --offline` is green on `8a92b6d`. BUILD SUCCESSFUL in 14s. `SharedUICommonTest` has 1 test, 0 failures.

`./gradlew :androidApp:assembleDebug --offline` is green on `8a92b6d`. BUILD SUCCESSFUL in 15s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green on `8a92b6d`. BUILD SUCCESSFUL in 1m 56s. The runner printed `Starting 7 tests on MealIn_Unlocked(AVD) - 16` and `Finished 7 tests on MealIn_Unlocked(AVD) - 16`. 7 tests, 0 failures. The result file recorded `BookmarkScreenTest.showsStubTitleThenDetailAndSendsBookmarkIntent` at 7.579 seconds. `FoodScreenTest.showsBananaCaloriesAndSendsLogIntent`, `HomeScreenTest.showsEatenBurnedRemainingAndSendsDayAndMealShortcut`, `OnboardingScreenTest.showsFinishedBudgetAndSendsNextIntent`, `RecipeScreenTest.showsListTitleSendsFilterIntentAndShowsDetailTitle`, `SettingsScreenTest.showsOzAndSendsWaterUnitIntent`, and `WaterScreenTest.showsConsumedMillilitresAndSendsLogIntent` passed.

## Device

`device_open` for host `local` and device `emulator-5554` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. The Gradle test above ran on that emulator.

After the test, `agent-device open com.sarmad.mealin --activity com.sarmad.mealin.bookmark.BookmarkScreenActivity --relaunch --foreground` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` The next step was to wait. `open com.sarmad.mealin --activity com.sarmad.mealin.bookmark.BookmarkScreenActivity --relaunch --foreground --wait 90000` waited and failed again: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: Waited 90003ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` This session did not reuse or close `t3-ab3923932798ebbda2c1de19`. `device_screenshot` for `emulator-5554` showed the launcher. The bookmark screen had already been shown by `BookmarkScreenTest` on `MealIn_Unlocked`. No Firebase App Distribution. No TestFlight.

## Local choices

### The opened row shows the stub title, then image, time, and calories

Why. `BookmarkState.opened` is the bookmark `BookmarkStore` publishes, then replaces. The stub title in `BookmarkStoreTest` is `Listed oats`. The replacement title is `Oat bowl`. `BookmarkAdapter` binds `title`, `imageUrl`, `time`, and `"${recipe.calories} kcal"`. `bookmark_calories` is `%1$d kcal`. `bookmark_time` places the integer. The screen passes those values through. It does not call `toFormatMinutes`. Recipe browsing beyond that row is out of scope.

Other ways. Hide the title until image, time, and calories are present. The stub title would stay off the screen. Show procedures, ingredients, and the macro columns. `BookmarkAdapter` does not bind those fields.

### The route uses a repository that returns no rows

Why. `BookmarkStore` takes `BookmarkRepository`, `RecipeStore`, and a `Clock`. androidApp has no SQLite driver, and this task does not add one. `ClosedBookmarkRepository` returns no rows. The UI test uses the debug host and the fixture. It does not use this repository. Water stays the start route. `RecipeStore` uses `https://example.test` and `mealHttpClient(androidHttpEngine())`, the same host the recipe route and the store tests already pass.

Other ways. Open `SqlDelightBookmarkRepository`. That needs a driver this task does not add. Seed the oat row inside `ClosedBookmarkRepository`. That invents a stored bookmark.

### The host activity observes the launch state

Why. The test shows a stub, captures `BookmarkIntent.Bookmark`, then replaces that state with the oat detail. `WaterScreenActivity` reads its launch state once. This host keeps the state in `mutableStateOf`, so the second state recomposes in the same activity. The stub has the title and no image, time, or calories. The detail state has `Oat bowl`, the image URL, time 15, and 320 kcal.

Other ways. Put the stub and the detail on one `BookmarkState`. Both titles would be on screen together. Recreate the activity for the detail state. That is a second launch of the same host.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `BookmarkScreenTest` opens `BookmarkScreenActivity` with the listed-oats stub, clicks Bookmark, then shows the oat detail.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 031a keeps `SettingsScreenActivity` out of the release app. The debug manifest registers `BookmarkScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `SettingsScreenActivity`. That edits the settings package.

### Absent text is a node count of zero

Why. `androidx.compose.ui.test.assertDoesNotExist` is not in the Compose UI test jar this app compiles against. `onAllNodesWithText` and `assertCountEquals(0)` are. The stub must not show `Oat bowl`, the image URL, `15`, or `320 kcal`. After the replacement, `Listed oats` must be gone.

Other ways. Call `assertIsNotDisplayed`. That fetches a node, and a missing node fails the fetch. Leave the absence unchecked. The stub and the detail could both stay on screen.
