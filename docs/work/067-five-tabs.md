# 067 Five tabs

Task 038. After the plan, Today shows five places in this order: Today, Activities, Add, Recipes, Progress. Add is the center action. Each place opens, and Today still shows the calorie number that was already on screen.

The other four places are titles. Their contents are later tasks. The shell does not read a budget.

## Committed

- `7a4155a` The failing journeys. No tab bar in that commit.
- `7a2971d` The five places on Android and iOS. Today still shows the calorie number.
- `b98af14` The Android bar uses the screen's green scheme.

## Checks

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 2m 17s. The runner printed `Starting 20 tests` and `Finished 20 tests` on MealIn_Unlocked. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 20 tests, 0 failures, 379.915 seconds.

An earlier Android run on the Pixel 6a crashed in `GoalJourneyTest` with `performMeasureAndLayout called during measure layout` from content capture. That phone is Android 17. The suite then ran on MealIn_Unlocked. The emulator was shut down before the simulator boot. The two suites did not run together.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The five places are drawn by `HomePlaces`. `StartScreen` calls it on the Today step. That step is where the plan button, the guest button, and a saved profile land, and `StartScreen` is not under this task's Owns. The call is the same kind of hook task 037 used for `OpenSaved`. The labels live in the app string files because strings stay in the apps.

There is no new store. Choosing a place does not change a budget or a row. The host already keeps the visible screen in the composable.

Android uses `ShortNavigationBar` with five equal items. The component's indicator token is `secondaryContainer`, which this theme does not set, so the bar colors are the theme's primary and primaryContainer. Add is a filled plus in the center. iOS uses a SwiftUI `TabView`, so iOS 26 keeps the system glass tab bar. Add is the center tab, with `plus.circle.fill`.

The new journey reaches Today as a guest. The plan journey, in the same green run, still opens Today after the plan and reads the same calorie label. Both openings use the Today step.
