# 070 Meal detail

Task 041. From a meal row on Today, the app opens that meal. It lists the logged foods and their stored calories. The person can change the amount or remove a food. Today updates. Restart. The edit remains.

## Committed

- `b8dfd93` The failing journeys. Today still opens a meal title and its stored total in that commit.
- `0c19919` The catalog name, the scaled snapshot, and the meal page that lists the food. The journey opens lunch, raises the amount, and removes the food.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest --offline --tests com.sarmad.mealin.foodlog.MealDetailTest` is green. BUILD SUCCESSFUL in 16s.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 2m 32s. The runner printed `Starting 23 tests` and `Finished 23 tests` on Pixel 6a - 17. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 23 tests, 0 failures, 523.119 seconds.

The green suites did not run at the same time. The Pixel suite finished before the iPhone suite started.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The meal page Today already opened is the detail. `today-page-meal` / `todayPageMeal` stays the stored meal integer, so an empty breakfast still reads `0`. The food line is `calories` through the existing `food_kcal` string. The quantity line is the stored quantity. More raises it by 1. Less lowers it by 1 and stops at 1. Remove deletes that food, and the meal row goes with it when it was the last food. Back reads the day again.

`MealFoodLog` has no name and no update. `docs/decisions/2026-12-10-meal-detail-reads-the-stored-foods.md` adds the list, the scaled snapshot, and `foodName`. The scale uses the stored calories. It does not read the catalog again. `snack` also matches a stored `snacks` row. `MealDetailStore` takes `MealDetailRepository` and `DayMeals`. The screen prints those values and does not scale them. `StartRoute` and both `StartScreen` files pass the store into Today, because that step is where the guest button lands, and those files are not under this task's Owns. The labels live in the app string files because strings stay in the apps. Water stays a later task.
