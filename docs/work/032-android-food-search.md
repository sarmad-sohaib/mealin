# 032 Android food search

Task 021. The work log is `docs/work/032-android-food-search.md`. `docs/work/031-lets-go-chunk.md` was not edited.

The Android food screen renders `FoodLogState` and sends `FoodLogIntent`. A search row shows the hit name. The row's calories are `LoggedFood.calories` when that logged food is the hit. The screen does not call `getCalculatedCalories`. Copy is in `strings_food.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-05-food-row-shows-logged-calories.md`.

## Committed

- `9e3deb5` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `2128b6a` Owns now includes the food `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 015 put `WaterScreenActivity`.
- `039ef6e` A food row shows `LoggedFood.calories`. The log control copies `foodId`, `servingId`, and `quantity` from that logged food. The meal type is `breakfast`. Regenerated `docs/decisions/INDEX.md`.
- `a38f690` The UI test is `androidApp/src/androidTest/kotlin/com/sarmad/mealin/foodlog/FoodScreenTest.kt`. No screen in that commit.
- The screen, `strings_food.xml`, the debug host activity, the debug manifest entry, and the food route in `MealNavHost`.

Status stays In progress.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin` failed on `a38f690`, before the screen existed. `:androidApp:compileDebugAndroidTestKotlin` failed. The compiler reported unresolved `FoodScreenActivity`, `FoodScreenLaunch`, `food_kcal`, and `food_log`. BUILD FAILED in 1m 41s.

## Local choices

### The row shows logged calories when the food ids match

Why. `FoodSearchHit` has no calories. `docs/decisions/2026-12-05-food-row-shows-logged-calories.md` says the row shows `LoggedFood.calories` when `logged.foodId` equals the hit id. The string is `%1$.0f kcal`, so 89f is the text `89 kcal`. The screen does not call `getCalculatedCalories`.

Other ways. Print `logged.calories` even when the id does not match a row. The outcome says the row's calories. Call `getCalculatedCalories` in the composable. That is the math the screen must not do.

### The log control copies the logged food

Why. `FoodLogIntent.LogMeal` needs a meal type, a food id, a serving id, and a quantity. The logged food already has the last three. The meal type is `breakfast`, the first day meal named in `docs/parity.md`, and the lowercase form the meal-row decision stores. The button is still on screen when `logged` is null. The click sends nothing then, so the screen does not invent a serving.

Other ways. Hardcode serving id 3 and quantity 1 for every tap. That measurement belongs to food id 2. Add lunch, dinner, and snack controls. The Done when list asks for one log intent.

### The button copy is Log meal

Why. `strings_water.xml` names the water control `Log water`. This control logs a meal, so the string is `Log meal`.

Other ways. Use the word `Log` alone. The water string names the thing being logged. Copy the legacy button id `btnLogMeal` onto the screen. That id is not user-visible copy.

### The UI test is an instrumentation under androidTest

Why. A JVM unit test does not pass a screen. Task 015 already added Compose UI test on `androidTestImplementation`. This task adds no dependency. `FoodScreenTest` opens `FoodScreenActivity` with one hit named Banana and a logged food whose calories are 89. The click captures `FoodLogIntent.LogMeal`. The test does not query SQLite and does not call `getCalculatedCalories`.

Other ways. Add Robolectric and assert from `testDebugUnitTest`. That is a new dependency. Skip the emulator. A JVM test alone does not pass a screen.

### The host activity is in the debug app

Why. The instrumented test runs in the app process. Task 015 keeps `WaterScreenActivity` out of the release app. The debug manifest registers `FoodScreenActivity` the same way.

Other ways. Put the activity in `main`. The release app would contain a test host. Reuse `WaterScreenActivity`. That edits the water package.

### Water stays the start route

Why. `docs/decisions/2026-12-02-nav-host-shows-one-named-route.md` says `MealNavHost()` still shows water. `MainActivity` is outside Owns, so its `MealNavHost()` call stays. The food route builds `FoodLogStore` with `ClosedFoodSearch` and `ClosedMealLog`. androidApp has no SQLite driver, and this task does not add one. `ClosedFoodSearch` returns no rows. `ClosedMealLog` returns a `LoggedFood` whose calories, protein, fat, and carbohydrates are 0 and whose food id, serving id, and quantity are the ones passed in. The UI test does not use these repositories. The fixture calories are already 89.

Other ways. Open `SqlDelightFoodSearch` from the host. That needs a driver this task does not add. Pass `AppGraph` from `MainActivity`. That edits a file outside Owns.
