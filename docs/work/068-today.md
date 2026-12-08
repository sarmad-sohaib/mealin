# 068 Today

Task 039. Today shows the day strip, then eaten, burned, and remaining, then breakfast, lunch, dinner, and snacks, then water, then the weight chart with the current weight and weigh-in. Water, a meal row, settings, Add, and weigh-in open and return. There is no Health Connect card and no premium card. The numbers are the stored day.

## Committed

- `cdeca1b` The failing journeys. No Today dashboard in that commit.
- `3438a8d` The stored day on Android and iOS. The journey scrolls the current weight into view before it compares that row with the chart.

## Checks

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 2m 48s. The runner printed `Starting 21 tests` and `Finished 21 tests` on MealIn_Unlocked. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 21 tests, 0 failures, 456.169 seconds.

The suites did not run at the same time. The emulator stayed booted while the simulator ran.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`TodayBoard` is the Today place inside `HomePlaces`. `StartRoute` and `StartScreen` pass `HomeDayState` in. That step is where the plan button, the guest button, and a saved profile land, and those files are not under this task's Owns. The call is the same kind of hook task 038 used for the five places. The labels live in the app string files because strings stay in the apps. The remaining number keeps the tag `start-today-calories` / `startTodayCalories`, so the earlier journeys still read it.

`HomeDayStore` computes remaining. The screen prints `state.remaining` and does not subtract. Water is `SqlDelightWaterRepository`. Burn is `ActivityDayBurn`, so an empty day is 0 from the store. The budget is the saved profile's `calorieBudget`. `MealLog.sq` has no day total, and logging is task 040, so the meal port returns zeros. A guest has no weight row, so the current weight is 0. The chart only places those two stored pound integers on the canvas. It does not convert them, and the printed weight is the stored integer.

Water, a meal, settings, and weigh-in are pages on this screen with Back. They show the stored title or number. They do not log water, search food, edit settings, or write a weigh-in. Add is the existing center tab. The day strip labels seven days around the stored date and sends `ShowDay`. That is the chip label, not a calorie total.
