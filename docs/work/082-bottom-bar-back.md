# 082 Bottom bar Back

Task 065. Android system Back from Activities, Add, Recipes, or Progress returns to Today. A re-tap of the selected tab pops that tab to its root. Each tab keeps the inner screen the person left. iOS Back pops only the current tab. First-run Android Back sends `OnboardingIntent.Back`. iOS screens use the system back button. Page backgrounds sit under the bars.

## Committed

- `0650c78` The task is In progress. The decision records tab-root Back, inner-stack restore, first-run Back, and the iOS system back button before the code.
- `d812c41` The failing journeys. Android Back from Activities still left the app, and first-run Back did not move the goal step.
- `4b64b9f` Each tab keeps its inner stack. Android Back at a tab root selects Today. iOS uses the system back button and draws the page background under the bars.
- `712a935` Records the first checks.
- `91b884b` The failing iOS journey. Logging water, opening water settings, and re-tapping Today still left Today at 0 while the tracker had 250.
- `c2bccad` A Today re-tap closes Water, including from water settings, and reloads the day.
- This commit records the checks after that fix.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --rerun-tasks` is green. BUILD SUCCESSFUL in 2m 4s. `testAndroidHostTest` ran 175 tests, 0 failures. `iosSimulatorArm64Test` ran 170 tests, 0 failures.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest` is green. BUILD SUCCESSFUL in 4m 58s. The runner printed `Starting 39 tests` and `Finished 39 tests` on Pixel 6a - 17. 0 skipped, 0 failed. `BottomBarBackJourneyTest` passed both tests.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 38 tests, 0 failures, 1226.914 seconds. `BottomBarBackJourneyTest` passed both tests. `testTodayRetapFromWaterSettingsShowsTheLoggedAmount` passed in 32.822 seconds.

The first run of that new journey failed: after logging 250 ml, opening water settings, and re-tapping Today, `todayWater` was still `0`. After the close-path fix, the same journey passed, and the full iOS scheme passed. Android and iOS did not run at the same time.

The first iOS bottom-bar run failed because a swipe did not pop the activity list while `MEALIN_UI_TEST` shortens animations. The journey now taps the system Back button. A later run failed because returning to Activities treated the tab tap as a re-tap and popped the list. The tab-bar hook now records the selected item before the tap. Leaving the activity log on a tab switch also closed the selected activity, because `onDisappear` ran while the path stayed on the log. The screen now closes the activity only when the path gets shorter.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`, iOS 26.5. That simulator showed the Liquid Glass tab bar. This machine has no iOS 18 simulator, so the solid green iOS 18 bars were not run here. No Firebase App Distribution. No TestFlight.

## Local choices

Android keeps each tab's inner stack with a `SaveableStateHolder` keyed by the tab. Re-tapping the selected bar item increments that tab's reset count, and the feature screen pops its own stack. iOS keeps the stack on the tab `NavigationStack`. A tab-bar tap hook pops the selected tab only when the tapped item was already selected before the tap.

The iOS journey taps the system Back button. The swipe stays available to the person. The journey does not depend on that gesture.

The Owns list now includes `Water`, `Barcode`, `Camera`, and `CustomFood`. Those screens sit on the Today and Add stacks and drew their own Back button.

Today's dark page keeps the previous fill `0x10 / 0x21 / 0x1E`. The shared page background uses that fill when the color scheme is dark.

iOS Today now remembers the open place. A re-tap calls `onWaterClosed` when Water is on the stack, including when water settings covers the tracker, then clears the path. `WaterScreen` still skips `onClosed` while settings covers the tracker, and it does call `onClosed` when the path is already empty. The other way was to reload Today on every re-tap, even from settings or weigh-in. Closing only the open place matches Android.

Issue items 4 and 7 stay out of this task. Add from Today still switches the tab. Catalog search speed is task 066.

Closes #65
