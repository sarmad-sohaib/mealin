# 054 Android camera

Task 030a. The work log is `docs/work/054-android-camera.md`. `docs/work/053-lets-go-chunk.md` was not edited.

The Android camera screen renders recognizer state and sends a describe intent. The food name is `combinedName` from `RecognizerResult.Foods`. The test sends `CameraIntent.Describe`. It does not parse JSON and it does not recompute calories. It does not open a camera device. Copy is in `strings_camera.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`, `docs/examples/android-log-water.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`, and `docs/decisions/2026-12-06-camera-screen-shows-the-recognizer-name.md`.

## Committed

- `1aaea5b` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `f8c1b8f` Owns now includes the camera `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 029a put `BookmarkScreenActivity`.
- `c24fafb` The screen shows `combinedName` from `RecognizerResult.Foods`. `Analyze` sends `CameraIntent.Describe` with the prompt already on the state. `Scan` sends `CameraIntent.Scan` with the photo bytes already on the state. Regenerated `docs/decisions/INDEX.md`.
- `eac4720` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/camera/CameraScreenTest.kt`. No screen in that commit.
- `8b4ad01` The screen, `strings_camera.xml`, the debug host activity, the debug manifest entry, and the camera route in `MealNavHost`.
- `2566260` The screen and the UI test cite the store decision, the expect/actual decision, and the recognizer-name decision.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin --offline` failed on `eac4720`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `CameraScreenActivity`, `CameraScreenLaunch`, `camera_food_name`, `camera_describe`, `camera_scan`, `camera_analyze`, `CameraIntent`, and `CameraState`, plus `Cannot infer type for type parameter 'T'`. BUILD FAILED in 5s.

`./gradlew :androidApp:testDebugUnitTest --offline` is green on `8b4ad01`. BUILD SUCCESSFUL in 2s. `SharedUICommonTest` has 1 test, 0 failures.

`./gradlew :androidApp:assembleDebug --offline` is green on `8b4ad01`. BUILD SUCCESSFUL in 2s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green on `8b4ad01`. BUILD SUCCESSFUL in 1m 6s. The runner printed `Starting 8 tests on MealIn_Unlocked(AVD) - 16` and `Finished 8 tests on MealIn_Unlocked(AVD) - 16`. 8 tests, 0 failures. The result file recorded `CameraScreenTest.sendsDescribeIntentAndShowsFixtureFoodName` at 3.583 seconds. `BookmarkScreenTest.showsStubTitleThenDetailAndSendsBookmarkIntent`, `FoodScreenTest.showsBananaCaloriesAndSendsLogIntent`, `HomeScreenTest.showsEatenBurnedRemainingAndSendsDayAndMealShortcut`, `OnboardingScreenTest.showsFinishedBudgetAndSendsNextIntent`, `RecipeScreenTest.showsListTitleSendsFilterIntentAndShowsDetailTitle`, `SettingsScreenTest.showsOzAndSendsWaterUnitIntent`, and `WaterScreenTest.showsConsumedMillilitresAndSendsLogIntent` passed.

`./gradlew :androidApp:testDebugUnitTest :androidApp:assembleDebug --offline` is green on `2566260`. BUILD SUCCESSFUL in 15s. `SharedUICommonTest` has 1 test, 0 failures.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green on `2566260`. BUILD SUCCESSFUL in 33s. The runner printed `Starting 8 tests on MealIn_Unlocked(AVD) - 16` and `Finished 8 tests on MealIn_Unlocked(AVD) - 16`. 8 tests, 0 failures. The result file recorded `CameraScreenTest.sendsDescribeIntentAndShowsFixtureFoodName` at 2.995 seconds. The same seven other screen tests passed.

## Device

`device_open` for host `local` and device `MealIn_Unlocked` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. The Gradle tests above ran on that emulator.

After the first connected run, `agent-device open com.sarmad.mealin --activity com.sarmad.mealin.camera.CameraScreenActivity --relaunch --foreground` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` The next step was to wait. `open com.sarmad.mealin --activity com.sarmad.mealin.camera.CameraScreenActivity --relaunch --foreground --wait 90000` waited and failed again: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: Waited 90003ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` This session did not reuse or close `t3-ab3923932798ebbda2c1de19`. `device_screenshot` for `emulator-5554` showed the launcher. The camera screen had already been shown by `CameraScreenTest` on `MealIn_Unlocked`. No Firebase App Distribution. No TestFlight.

## Local choices

### The screen shows combinedName and does not read the ingredient rows

Why. `recorded.json` sets `combined_food_name` to `Oats and milk`. `RecognizerResult.Foods.combinedName` is that name. The screen places it with `camera_food_name`, which is `%1$s`. The row `Oats` and its calories, protein, fat, carbohydrates, and grams stay on the result. The screen does not read them and does not recompute calories.

Other ways. Show each ingredient name. The task shows the fixture food name, which is `combined_food_name`. Format a calorie total from the rows. That is calorie math in the app.

### Analyze sends the prompt, and Scan sends the bytes already on the state

Why. `DescribeFoodFragment` calls `describeFromAi` with the describe field text. The button text is `Analyze`. `CameraFragment` calls `scanFoodFromAi` with image bytes. `FoodRecognizerTest` describes `oats and milk` and scans the bytes `1, 2, 3`. The labels are `Describe`, `Scan`, and `Analyze` from `strings.xml`. The screen does not open a camera device. It does not add CameraX or a camera permission.

Other ways. Add a `CameraStore` in `sharedLogic`. This task does not touch `sharedLogic`. Add CameraX so Scan captures a photo. The test supplies text or bytes and must not open a camera device.

### The route calls HttpFoodRecognizer at https://example.test

Why. Task 030 writes no production host. `FoodRecognizerTest` and the recipe route already pass `https://example.test`. The route types the value as `FoodRecognizer` and constructs `HttpFoodRecognizer` with `mealHttpClient(androidHttpEngine())`. Water stays the start route. The UI test uses the debug host. It does not use this recognizer.

Other ways. A recognizer that returns `Failed` and never calls HTTP. That is a second client beside `FoodRecognizer`. Pass a host from `MainActivity`. That edits a file outside Owns.

### The host activity observes the launch state

Why. The test shows the prompt, captures `CameraIntent.Describe`, then replaces the state with `RecognizerResult.Foods`. `WaterScreenActivity` reads its launch state once. This host keeps the state in `mutableStateOf`, so the food name recomposes in the same activity. The first state has no result. The replacement has combined name `Oats and milk`.

Other ways. Put the name on the first state. The test would not show that the name comes from the returned result. Recreate the activity for the result. That is a second launch of the same host.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `CameraScreenTest` opens `CameraScreenActivity` with the prompt `oats and milk`, clicks Analyze, then shows `Oats and milk`.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 029a keeps `BookmarkScreenActivity` out of the release app. The debug manifest registers `CameraScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `BookmarkScreenActivity`. That edits the bookmark package.

### The describe label is a text node beside the field

Why. The describe field shows the prompt. The label is `Describe`. A `Text` node is what `onNodeWithText` finds, the same way the other screens expose copy. The field value is the prompt. `Analyze` and `Scan` are buttons.

Other ways. Put `Describe` only on the `TextField` label. The merged semantics tree may not expose that label as its own text node. Leave the field unlabeled. The screen would not show the word `Describe`.
