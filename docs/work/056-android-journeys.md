# 056 Android journeys

Task 032a. The work log is `docs/work/056-android-journeys.md`. No other work log was edited.

The three journeys were not written. The installed app cannot reach onboarding, food, or bookmarks. Status stays Ready. No branch, no commit, no pull request, no push.

Checkout: `/Users/sarmadsohaib/.t3/worktrees/MealIn/t3-1c5ca911-2159db64045d0b52` at `2c31e8c` on `t3/1c5ca911`. That toplevel is not `/Users/sarmadsohaib/AndroidStudioProjects/MealIn`.

## Read

- `AGENTS.md`
- `docs/PLAN.md`
- `docs/REVIEW.md`
- `docs/WORKFLOW.md`
- `docs/tasks/032a-android-journeys.md` (Status Ready)
- `docs/decisions/2026-11-27-test-strategy.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`
- `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md`
- `androidApp/src/main/kotlin/com/sarmad/mealin/MainActivity.kt`
- `androidApp/src/main/kotlin/com/sarmad/mealin/navigation/MealNavHost.kt`
- `androidApp/src/main/AndroidManifest.xml`
- `androidApp/src/debug/AndroidManifest.xml`
- Screen tests: `OnboardingScreenTest`, `FoodScreenTest`, `BookmarkScreenTest`, and the other `androidTest` screen tests
- Debug hosts: `OnboardingScreenActivity`, `FoodScreenActivity`, `BookmarkScreenActivity`
- Screens: `OnboardingScreen`, `FoodScreen`, `BookmarkScreen`, `HomeScreen` (`onMealShortcut`)
- Stores: `OnboardingStore`, `FoodLogStore`, `BookmarkStore`

## What cannot be reached

`MainActivity` is the only launcher activity. It calls `MealNavHost()` with no route. `MealNavHost` defaults to `MealRoute.Water` and shows that one screen. Nothing in the product changes the route. There is no navigation library.

- Onboarding. `OnboardingRoute` runs only when the caller passes `MealRoute.Onboarding`. `OnboardingScreen` sends `OnboardingIntent.Next`. It does not open another screen.
- Food. `FoodRoute` runs only when the caller passes `MealRoute.Food`. `HomeRoute` sets `onMealShortcut` to an empty lambda, so a meal shortcut does not open food. `FoodScreen` lists `state.results` and sends `FoodLogIntent.LogMeal` only when `state.logged` is already set. The route builds `FoodLogStore` with `ClosedFoodSearch` (no hits) and `ClosedMealLog` (zero calories, protein, fat, and carbohydrates, and `loggedFood` returns null). The screen has no search field, so that route never shows a catalog row or a logged snapshot.
- Bookmarks. `BookmarksRoute` runs only when the caller passes `MealRoute.Bookmarks`. `BookmarkStore` starts with no opened id. `ClosedBookmarkRepository` returns no rows. `RecipeStore` uses `https://example.test` and `mealHttpClient(androidHttpEngine())`, not a local fake client. `BookmarkScreen` renders `state.opened` and sends `BookmarkIntent.Bookmark` for that row. With no opened row, the stub never appears.

The debug activities (`OnboardingScreenActivity`, `FoodScreenActivity`, `BookmarkScreenActivity`) are the existing per-screen tests. They render injected state. They are not a path in the installed app, and this task does not use them as the journey.

## Product change that would be required

The running app would need a way off Water onto onboarding, food, and bookmarks. `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md` keeps one named route, keeps Water as the start, and keeps `MealNavHost()` on water. A test must not pass a route the launcher never passes, and it must not add a navigator the app does not have.

Food would also need `FoodLogStore` wired to the fixture catalog or the bundled catalog, and a meal log whose `LoggedFood` is the snapshot already on the store, shown by the screen. Bookmarks would need a local fake recipe client so the stub is on screen before the detail. Those wires live in `MealNavHost`, which this task does not own and must not edit. Task 030a is editing that file in another checkout.

## Checks

No Gradle command. No emulator session. `device_open` was not called, because no app was launched. No Firebase App Distribution. No TestFlight.

## Local choice

Stop before Status, tests, or a pull request. A journey file under `androidApp/src/androidTest/kotlin/com/sarmad/mealin/journey/` cannot open these screens through the installed app. Writing that file would either launch a debug host or call `MealNavHost` with a route `MainActivity` never passes. Both are outside this task.

Other ways. Edit `MealNavHost` or `MainActivity` so a control changes the route and the food and bookmark routes use the catalog and a local fake client. That is production code, and this task forbids it. Drive `OnboardingScreenActivity`, `FoodScreenActivity`, and `BookmarkScreenActivity`. Those hosts belong to the existing screen tests and inject state instead of walking a wired store.
