# 069 Add food

Task 040. Add opens from the center action and from Today. It searches the offline catalog. The shelves are All, My foods, My meals, Scanned, and Described. The person picks breakfast, lunch, dinner, or snacks, opens a food, and logs it. Today shows that meal's stored calories. Restart. The meal is still there.

## Committed

- `981df2b` The failing journeys. No Add screen and no stored-day read in that commit.
- `12b3c14` The catalog search, the log, and the stored day on Today. The journey opens the first catalog row when two foods share the medium banana name. It scrolls the day chip into view before tapping it.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest --offline --tests com.sarmad.mealin.foodlog.StoredDayMealsTest --tests com.sarmad.mealin.customfood.FoodShelvesTest` is green. BUILD SUCCESSFUL in 57s.

`ANDROID_SERIAL=adb-26091JEGR12275-FhVBoi._adb-tls-connect._tcp ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 3m 21s. The runner printed `Starting 22 tests` and `Finished 22 tests` on Pixel 6a - 17. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 22 tests, 0 failures, 547.640 seconds.

The green suites did not run at the same time. The Pixel suite finished before the iPhone suite started.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `adb-26091JEGR12275-FhVBoi._adb-tls-connect._tcp`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`AddFoodScreen` is the Add place inside `HomePlaces`, and the Today header opens that same place. `StartRoute` and `StartScreen` pass it in. That step is where the plan button, the guest button, and a saved profile land, and those files are not under this task's Owns. The call is the same kind of hook task 039 used for the stored day. The labels live in the app string files because strings stay in the apps. The Add title keeps the tag `home-place-page-add` / `homePlacePageAdd`, so the five-places journey still reads "Add".

`MealLog.sq` had no day total, and `FoodSearchHit` has no serving. `docs/decisions/2026-12-09-add-food-reads-the-stored-day.md` adds `caloriesOnDate`, `firstServing`, and `allFoods`. `SqlDelightDayMeals` sums the stored calories. The screen prints those integers and does not subtract. The calorie line is `logged.calories` through the existing `food_kcal` string. Quantity 1 is the one serving the person logs. The meal type for snacks is `snack`. Search from another shelf returns to All, because the iOS tab keeps Add mounted. While Add is showing, the iOS journey checks that Today's calorie label is not hittable. The catalog has two foods named "Banana, Medium, 7\" - 7 7/8\" Long", so the journey opens the first row. The old `FoodScreen` path is unchanged. Creating a food, a meal, a scan, or a description stays a later task. The home fixture waits until the recorded Show day label is on screen.
