# 066 Plan

Task 037. After the Part 3 title, the app asks activity, meals per day, and meal quality, then predicted weight. Maintain skips predicted weight. The plan result writes the profile before the button. A restart reads the stored calorie budget on Today.

The numbers on the screens come from `OnboardingStore`. The screens do not compute a budget, a date, or a unit conversion.

## Committed

- `f5dfc20` The failing journeys and the plan decision. No plan screen in that commit.
- `5dc4f58` The plan pages on `OnboardingStore`, and the Android and iOS screens.

## Checks

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 5m 10s. The instrumented runner printed `Starting 19 tests` and `Finished 19 tests` on MealIn_Unlocked. 0 skipped, 0 failed.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green. BUILD SUCCESSFUL in 2m 1s. `testAndroidHostTest` ran. `iosSimulatorArm64Test` ran.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 19 tests, 0 failures, 634.579 seconds.

An earlier Android run on the Pixel 6a found no Compose hierarchy, so the activity had not launched. The suite then ran on MealIn_Unlocked. One of those runs missed the splash while the iOS suite was also running, and the goal sentence was `Mar 28` because the device clock is 2026-12-08. The quiet rerun above passed, including both plan journeys.

An earlier iOS run missed the bookmark control while the emulator was also busy. The green full run passed that test.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The goal journey checks that the reach sentence is "Lose 26 lb by" plus a month and a day, and that the budget is 1895. It does not pin March 27. The store test still pins 2026-12-07, which lands on March 27. On 2026-12-08 the same 110 days land on March 28.

The plan journey's opening wait accepts the splash or the welcome line. A slow emulator can finish the 1.6 second splash before the test looks.

The weight goal and the weight log are written only when the saved profile carries a current weight, so the pager finish test does not touch a missing table. `profile()` does not return those rows. The store test reads `WeightGoal` and `WeightLog`.
