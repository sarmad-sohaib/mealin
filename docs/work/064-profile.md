# 064 Profile

Task 035. After the Part 1 title, one screen shows gender, age, height, and current weight. Next opens the Part 2 title and does not write the database.

The numbers on the screen come from `OnboardingStore`. The screens do not convert centimetres, pounds, or a birth year. `StartStore` stays on Part 1.

## Committed

- `fcbfe83` The failing journeys and the profile decision. No profile screen in that commit.
- `6884a10` The profile opening on `OnboardingStore`, and the Android and iOS screens.

## Checks

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 3m 47s. The instrumented runner printed `Starting 15 tests` and `Finished 15 tests` on MealIn_Unlocked. 0 skipped, 0 failed.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green. BUILD SUCCESSFUL in 47s. `testAndroidHostTest` was UP-TO-DATE on these store sources. `iosSimulatorArm64Test` ran.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 15 tests, 0 failures, 277.229 seconds.

An earlier Android run missed the splash in `FirstLaunchTest.guestTargetOpensTodayAndASavedProfileReturnsThere`. The 1.6 second beat had finished while the main thread was still starting. The beat now starts once the main thread can draw. The same suite then passed.

An earlier iOS run failed `FirstLaunchTest.testSplashThenIntroAndStartNowOpensPartOne` because START NOW left the intro on screen. The profile journey in that run opened Part 1. The same screens passed on the next run.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The profile path is `OnboardingStore` opened on `Body`. A second store would keep gender, age, height, and weight in two places. The pager opening stays `Gender` for the water journey.

`SetGender` swaps an unpicked height and weight to the female or male defaults. CaloSync fills height before a later gender change can swap it. This screen starts with both values unpicked, so the female defaults stay reachable until the person picks one. The decision records that.

Part 2 is the title only. Goal pages are task 036.

`delayAfterTheScreenIsUp` runs the Android splash and Part 1 title beats off the UI dispatcher, after the main thread can draw. A Compose test clock does not skip them, and a cold start does not spend them before the first frame.
