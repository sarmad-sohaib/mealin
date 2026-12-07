# 065 Goal

Task 036. After the Part 2 title, the app asks the main goal, the target weight, how fast, then shows the achievable step. Maintain skips those three pages and opens the Part 3 title. Nothing writes the profile.

The numbers on the screens come from `OnboardingStore`. The screens do not compute a BMI, a calorie budget, or a unit conversion.

## Committed

- `1c3cb10` The failing journeys and the goal decision. No goal screen in that commit.
- `ae3408d` The goal pages on `OnboardingStore`, and the Android and iOS screens.

## Checks

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 1m 57s. The instrumented runner printed `Starting 17 tests` and `Finished 17 tests` on MealIn_Unlocked. 0 skipped, 0 failed.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green. BUILD SUCCESSFUL in 46s. `testAndroidHostTest` ran. `iosSimulatorArm64Test` ran.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 17 tests, 0 failures, 252.609 seconds.

An earlier Android run could not read the lose-weight insight because the card merges that text into itself. The journey reads the unmerged node. The next run reached the target page, and the title was `What is yourtargetweight?` because the string resources had trimmed the spaces. Those two pieces are quoted. The same suite then passed.

An earlier iOS run left the intro on screen after Continue as a Guest. That guest test passed on its own, and the green full run passed it too. Another full run tapped the bookmark before the detail was on screen. The next full run passed, including both goal journeys.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The goal target is a separate integer from the pager's `targetWeightLb` double. The pager tests still see the untruncated suggestion. A profile `SetGoal` clears a chosen target and a chosen pace.

Back moves one page. The shipping CaloSync path skips from pace back to the main goal. The decision records that.

Maintain does not write an activity log. The activity pages are task 037.

The reach date uses the UTC clock. The store test pins 2026-12-07, which lands on March 27. The journeys assert that sentence on the same UTC day.
