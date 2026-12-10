# 073 Activities

Task 044. The Activities tab shows today. The person opens the activity list, logs one, and returns. Today shows the stored burn. Restart. The activity and the burn remain. The screens do not recompute the burn.

## Committed

- `7559e41` The decision. `ActivityState.burned` is `ActivityDayBurn` for the clock's UTC day. The list and the level come from the catalog. A duration below 1 does not write.
- `358037e` The failing journeys. Activities was still the place title in that commit, so `activity-burn` was absent. That commit also adds `ActivityStoreTest` before `ActivityStore` exists. The Android journey was missing the `onNodeWithText` import there. `ac46502` adds the import.
- `ac46502` The activity list, the log, and the stored burn on Today. The journey logs catalog activity 138, Animal Care, at the low level for 30 minutes.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green. BUILD SUCCESSFUL in 1m 5s. `ActivityStoreTest` is 2 tests, 0 failures, on the Android host and on `iosSimulatorArm64`.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 2m 55s. The runner printed `Finished 26 tests on Pixel 6a - 17`. 0 skipped, 0 failed. `ActivityJourneyTest` took 8.62s.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 26 tests, 0 failures, 730.735 seconds. `ActivityJourneyTest` passed in 45.639 seconds.

The Pixel suite finished before the iPhone suite started. The shared-logic suite finished after both.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`ActivityStore` takes `ActivityLogRepository` and a `Clock`. It does not import a SQLDelight implementation. `burned` is `ActivityDayBurn.calories`, not `dailySummary.totalCaloriesBurned`. The store test feeds `burnedCalories` 10.6 and a summary total of 10, and the state publishes 11. The logged name and duration come from the summary. Medium is the selected level when that name is present. The journey then sends low. A guest has no weight row, so the repository uses its 154 lb path. The journey reads the integer on the Activities tab and expects Today to show that same text. It does not multiply a MET.

`HomePlaces` shows the screen on Activities. The page title stays Activities, so the five-place journey still reads it. `StartRoute` and both `StartScreen` files pass the screen in. Those files are not under this task's Owns. The decision names them. Health Connect and HealthKit stay out. Create food stays task 045.
