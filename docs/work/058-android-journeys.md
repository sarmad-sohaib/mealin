# 058 Android journeys

Task 032a. The work log is `docs/work/058-android-journeys.md`. Status stays Ready. The task is not Done. No branch, no commit, no push, no pull request. No production edit.

## Read

`AGENTS.md`, `docs/PLAN.md`, `docs/REVIEW.md`, `docs/WORKFLOW.md`, `docs/tasks/README.md`, `docs/tasks/032a-android-journeys.md`, `docs/decisions/2026-11-27-test-strategy.md`, `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, and `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`.

Installed-app start path: `androidApp/src/main/kotlin/com/sarmad/mealin/MainActivity.kt` and `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/MealNavHost.kt`. Screen tests under `androidApp/src/androidTest`. Debug hosts under `androidApp/src/debug` and `androidApp/src/debug/AndroidManifest.xml`. Launcher manifest: `androidApp/src/main/AndroidManifest.xml`.

`docs/tasks/030a-android-camera.md` and `docs/tasks/030b-ios-camera.md` are Done. `MealNavHost` now has `MealRoute.Camera` and `CameraRoute`.

## What cannot be reached

The installed app cannot walk onboarding, then food, then bookmarks.

`androidApp/src/main/AndroidManifest.xml` has one activity, `.MainActivity`, with `MAIN` / `LAUNCHER`. `MainActivity.onCreate` calls `MealNavHost()` with no route. `MealNavHost` defaults to `MealRoute.Water`. That branch builds `WaterStore` on `ClosedWaterRepository` and shows `WaterScreen`. The only callback is `onIntent`, which calls `waterStore.apply`. `WaterScreen` sends `WaterIntent.SelectContainer` and `WaterIntent.LogWater`. It does not change `MealRoute`.

`OnboardingRoute`, `FoodRoute`, and `BookmarksRoute` run only inside `if (route == MealRoute.…)` . Nothing in `androidApp/src/main` passes `MealRoute.Onboarding`, `MealRoute.Food`, or `MealRoute.Bookmarks`. There is no second launcher activity, no deep link, and no intent extra that selects a route. `MealRoute.Camera` is the same shape: `CameraRoute` runs only when a caller passes `MealRoute.Camera`. `MainActivity` does not. Camera being Done does not connect Water to onboarding, food, or bookmarks.

The routes that do exist are closed fakes, so reaching them would still not be the journeys in the task:

- `OnboardingRoute` uses `ClosedOnboardingRepository`. `profile()` returns null and `insertProfile` does nothing.
- `FoodRoute` uses `ClosedFoodSearch`, which returns an empty list, and `ClosedMealLog`, which returns a `LoggedFood` with calories, protein, fat, and carbohydrates all `0f`. It does not read the fixture catalog or the bundled catalog.
- `BookmarksRoute` uses `ClosedBookmarkRepository` and `RecipeStore(baseUrl = "https://example.test", http = mealHttpClient(androidHttpEngine()))`. That client is the platform HTTP engine, not a local fake.

The existing screen tests are not this path. `OnboardingScreenTest` opens `OnboardingScreenActivity`, `FoodScreenTest` opens `FoodScreenActivity`, and `BookmarkScreenTest` opens `BookmarkScreenActivity`. Those activities live in `androidApp/src/debug` and are declared only in the debug manifest. Each one renders a state the test planted. They are not the installed app. This session did not drive them.

## Product change required

A journey in `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/` cannot open these screens unless production code changes. The installed app would need a route change that `MainActivity` actually uses, from the Water start through onboarding, then food, then bookmarks. Food would need a search and meal log on the fixture catalog or the bundled catalog, with the recipe and barcode engines offline, so the logged row is the snapshot that store already produced. Bookmarks would need a local fake recipe client so the stub appears before the detail. Those edits are outside this task's Owns. `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md` says `MealNavHost()` still shows water, and that passing a route shows that one screen. This task does not add a navigator and does not pass a route the launcher never passes.

## Not done

Status in `docs/tasks/032a-android-journeys.md` is still Ready. It was not set to In progress and not set to Done. No tests were added. `./gradlew :androidApp:connectedDebugAndroidTest` was not run. No pull request.

`./gradlew :androidApp:assembleDebug` was run only to produce an APK to install for the start-screen launch. BUILD SUCCESSFUL in 17s.

## Device

`device_open` for host `local` and device `MealIn_Unlocked` returned serial `emulator-5554`, name `MealIn_Unlocked`, Android 16. Session `t3-82c6c58acf58b63aecd57b1b`.

The app was not installed. `agent-device install com.sarmad.mealin` of `androidApp/build/outputs/apk/debug/androidApp-debug.apk` reported `Installed: com.sarmad.mealin`.

`agent-device open com.sarmad.mealin --relaunch` failed. Quoted error: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.`

The same open was run once with `--wait 120000`. It failed again: `Error (DEVICE_IN_USE): Device is already in use by session "t3-ab3923932798ebbda2c1de19". Not dispatched. Next: Waited 120001ms for this device and it stayed busy. The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. Only if that session is yours: reuse --session t3-ab3923932798ebbda2c1de19, or run agent-device close --session t3-ab3923932798ebbda2c1de19 first.` This session did not reuse or close `t3-ab3923932798ebbda2c1de19`.

`device_screenshot` for `emulator-5554` showed the Android launcher: Monday, Dec 7, with Play Store, Gmail, Photos, YouTube, Phone, Messages, and Chrome. MealIn was not in the foreground. The Water start screen was not shown.
