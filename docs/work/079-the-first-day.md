# 079 The first day

Task 050. A new install walks splash, intro, profile, the goal pages, activity, meals per day, meal quality, and the plan, then Today. It logs a catalog food and some water. Language is not on this walk. After the app is stopped, the calorie number, the meal, and the water are still the numbers that were on screen. The test does not subtract them.

## Committed

- `4b4f6c7` The task is In progress. The board lists it there.
- `2dfe939` The Android and iOS journeys. No production source in that commit.

## Checks

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest` is green. BUILD SUCCESSFUL in 4m 13s. The runner printed `Starting 34 tests` and `Finished 34 tests` on Pixel 6a - 17. The build exited 0.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 34 tests, 0 failures, 987.172 seconds. `FirstDayJourneyTest` took 72.912 seconds.

An earlier Android run overlapped that iOS scheme. `CreateFoodJourneyTest` then crashed while the activity was destroyed, with `ArrayIndexOutOfBoundsException` in the Compose slot table, and the suite stopped at 11 tests. The same suite, run after the iOS scheme had finished, passed all 34.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The walk taps Start now. It does not tap Continue as a guest, and it does not open Language.

Lose weight is the goal, so the target, the pace, the achievable page, and predicted weight are on the path. The pickers stay on the stored defaults. The test reads `plan-budget` and the calorie number Today shows. After the meal it keeps the calorie number that is on screen. It does not subtract the meal from the budget.

The logged food is the catalog banana the add-food journey already uses. The water amount is the number on the tracker after Log water. Today is checked against that number.

Android instrumentation dies if the test runs `am force-stop` on its own package, so the journey closes the activity and launches it again. That drops the activity stores and reads the databases. iOS calls `terminate()`, which kills the process. The second iOS launch does not pass `-FreshInstall`.

`-FreshInstall` and `MEALIN_UI_TEST` are the same launch setup as the other installed-app journeys. They clear the user databases and arm the splash. They do not skip a screen.

The water Back control sits above the log button. The journey scrolls Back into view before tapping it.
