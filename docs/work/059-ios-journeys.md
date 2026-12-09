# 059 iOS journeys

Task 032b. The work log is `docs/work/059-ios-journeys.md`. No other work log was edited.

The three journeys were not written. The installed app cannot reach onboarding, then food, then bookmarks. Status stays Ready. The task was not marked Done. No branch, no commit, no pull request, no push.

Checkout: `/Users/sarmadsohaib/.t3/worktrees/MealIn/t3-4d97a28b-7688acff6a5cb1e3` at `6a5fe92b08d409c65650e1f3341ca09999d94eea` on `t3/4d97a28b`. That toplevel is not `/Users/sarmadsohaib/AndroidStudioProjects/MealIn`.

## Read

- `AGENTS.md`
- `docs/PLAN.md`
- `docs/REVIEW.md`
- `docs/WORKFLOW.md`
- `docs/tasks/README.md`
- `docs/tasks/032b-ios-journeys.md` (Status Ready)
- `docs/decisions/2026-11-27-test-strategy.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md` (the Swift interop decision from task 004)
- `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`
- `docs/tasks/030b-ios-camera.md` (Status Done)
- `iosApp/iosApp/iOSApp.swift`
- `iosApp/iosApp/Navigation/MealNav.swift`
- `iosApp/iosApp/Water/WaterScreen.swift`
- `iosApp/iosApp/Onboarding/OnboardingScreen.swift`
- `iosApp/iosApp/FoodLog/FoodLogScreen.swift`
- `iosApp/iosApp/FoodLog/FixedFoodLogRepository.swift`
- `iosApp/iosApp/Bookmark/BookmarkScreen.swift`
- `iosApp/iosApp/Bookmark/FixedBookmarkRepository.swift`
- `iosApp/iosApp/Recipes/FixedRecipeClient.swift`
- Screen tests: `OnboardingScreenTest`, `FoodLogScreenTest`, `BookmarkScreenTest`

## What cannot be reached

`iOSApp` shows `MealNav(store: water)`. `MealNav.selectedRoute` reads `ProcessInfo.processInfo.arguments` and returns a route only for `-OnboardingFixture`, `-FoodFixture`, `-RecipeFixture`, `-HomeFixture`, `-SettingsFixture`, `-BookmarkFixture`, or `-CameraFixture`. With none of those, it returns nil and the body shows `WaterScreen` in a `NavigationStack`. Nothing in the product changes that route after launch. A search of `iosApp/**/*.swift` finds no `NavigationLink` and no `navigationDestination`.

Task 030b is Done. Its route is another launch argument, `-CameraFixture`. It does not connect water, onboarding, food, and bookmarks.

- Onboarding. `OnboardingRoute` runs only when `-OnboardingFixture` is a launch argument. `OnboardingScreen` sends `OnboardingIntentNext`. It does not open another screen. `OnboardingScreenTest` appends `-OnboardingFixture` and `-OnboardingBudget`. That is one screen, not a journey from the installed start.
- Food. `FoodRoute` runs only when `-FoodFixture` is a launch argument. `WaterScreen` sends `WaterIntentSelectContainer` and `WaterIntentLogWater`. It has no control that opens food. `FoodLogScreenTest` appends `-FoodFixture` and asserts the fed banana row. Turning the network off cannot be part of a journey that never leaves water.
- Bookmarks. `BookmarkRoute` runs only when `-BookmarkFixture` is a launch argument. `RecipeRoute` is the same kind of root, behind `-RecipeFixture`. Neither is reachable from water. `BookmarkScreenTest` appends `-BookmarkFixture`, sees the stub title `Listed oats`, taps bookmark, and then sees `Oat bowl`. That launch argument is not a walk from one screen to the next.

## Product change that would be required

The running app would need a way off Water onto onboarding, then food, then bookmarks, with no fixture argument. `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md` keeps one named route and keeps Water as the start. `MealNav` follows that shape: one screen, and Water when no fixture argument is set. `docs/PLAN.md` says later UI tasks add one route and then stop. Adding a path between those routes is production Swift under `iosApp/iosApp/`, which this task does not own and must not edit. It is also new product behavior, which the task lists as out of scope.

Food, once reachable with the network off, would need the logged row on screen to be the snapshot the store already produced. `FoodRoute` builds `FoodLogStore` with `FixedFoodSearchRepository` and `FixedMealLogRepository`. `FoodLogScreen` shows `fedFoodLogState()` only while `-FoodFixture` is set. Bookmarks, once reachable, would need the stub on screen before the detail. `BookmarkScreen` shows `stubBookmarkState()` only while `-BookmarkFixture` is set, and on that flag the bookmark button assigns `detailBookmarkState()` in the view. `makeBookmarkStore()` uses `FixedBookmarkRepository`, which starts with no rows, and `makeRecipeStore()`, whose client is `https://example.test` through `iosHttpEngine()`. Those wires are in `iosApp/iosApp/`.

## Launch

`device_open` for host `local` and device `4E59DF84-C43F-4459-8A5B-CB52EFAD7531` (iPhone 17, iOS 26.5) succeeded. Session `t3-e2f3e9b09e37cc5be5faa4d2`.

`agent-device open com.sarmad.mealin.MealIn --relaunch` failed:

```
Error (DEVICE_IN_USE): Device is already in use by session "t3-366ab1afdb1234abcf519249". Not dispatched. Next: The holding session may belong to another agent or user. Run agent-device devices and open another device with a device selector. To wait for the device to free up, run the same open with --wait <ms>. Only if that session is yours: reuse --session t3-366ab1afdb1234abcf519249, or run agent-device close --session t3-366ab1afdb1234abcf519249 first.
```

The same open with `--wait 60000` waited 60006ms and the device stayed busy. The next hint was to open another device, or, only if that session is this one, reuse or close `t3-366ab1afdb1234abcf519249`. This task did not reuse or close that session, and it did not open another simulator. `device_screenshot` showed the simulator home screen (Monday 7, Maps, Calendar, Photos, Reminders, News, Health, Wallet, Settings, Safari, Messages). MealIn was not the front app, so the water start screen was not shown.

## Checks

No `xcodebuild`. No `./gradlew :sharedLogic:iosSimulatorArm64Test`. No Firebase App Distribution. No TestFlight.

## Local choice

Stop before Status, tests, or a pull request. A journey file under `iosApp/iosAppUITests/` cannot open these screens through the installed app. Writing that file would launch with `-OnboardingFixture`, `-FoodFixture`, or `-BookmarkFixture`. Those flags select one root. They are not a journey.

Other ways. Edit `MealNav` or the screens so a control changes the route, and wire food and bookmarks so a logged snapshot and a bookmark stub appear from the store. That is production Swift, and this task forbids it. Keep the existing screen tests as the journeys. They already pass a fixture argument and do not walk from water.
