# 063 First launch

Task 034. A new install shows the splash logo, then intro. Start now stops on Part 1. Continue as a guest stores the chosen calorie target and opens Today. A saved profile opens Today.

The calorie number on Today is `calorieTarget` from `StartStore`. The screens do not add, clamp, or pick the band. Part 1 does not open the profile screen. That screen is task 035.

## Committed

- `26b5368` The failing journeys, the start copy, and the decision. No start store in that commit.
- `7fa31ab` The start store, the Android and iOS screens, and the guest write.

## Checks

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest :sharedLogic:testAndroidHostTest --offline` is green. BUILD SUCCESSFUL in 2m 27s. The instrumented runner printed `Starting 14 tests` and `Finished 14 tests` on MealIn_Unlocked. 0 skipped, 0 failed.

`./gradlew :sharedLogic:iosSimulatorArm64Test --offline` is green. BUILD SUCCESSFUL in 44s.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 14 tests, 0 failures, 169.622 seconds.

An earlier iOS run failed `JourneysTest` because `-OpenWater` stayed selected after a tap, so onboarding, food, and bookmarks never opened. The same production code, with the launch argument used only as the first screen, passed those three journeys.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`GuestCalorieWriter` stores the guest row. `OnboardingStore.finish` would compute a different budget from a full profile, and adding the write to `OnboardingRepository` would change `FixedOnboardingRepository`, which this task does not own.

Today in this task is the start-package screen that shows the stored target. The Home dashboard is task 039.

The Android driver passed a null binding through to `execSQL`, because the guest weight goal leaves goal, activity level, and target date null. The iOS driver binds an empty profile activity as a zero-length string. `addressOf(0)` on an empty byte array aborted the process.

An iOS UI-test launch sets `MEALIN_UI_TEST`. The 1.6 second splash wait starts when the test reads the logo, because the runner spends longer than that attaching. That launch also turns view animations off. A normal launch still starts the wait when the logo appears.
