# 072 Progress

Task 043. The Progress tab shows weight. The person logs a weight, opens weight settings, changes the goal through the goal steps, and opens personal info. Restart. The weight and the goal remain.

## Committed

- `6f38ac4` The decision. A returning goal stops on the goal steps and writes the stored goal.
- `ab883a8` The failing journeys. Progress was still the place title in that commit.
- `3982489` The weight log, the goal return, and personal info. The journey logs 180 pounds, walks Lose Weight, and reads personal info `MALE`, age 0, height 0. A blank goal has no text element on iOS, so that line is absent until the goal is stored.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest --offline --tests com.sarmad.mealin.weight.WeighInTest --tests com.sarmad.mealin.onboarding.OnboardingStoreTest` is green. BUILD SUCCESSFUL in 25s.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green. BUILD SUCCESSFUL in 2m 48s. The runner printed `Finished 25 tests on Pixel 6a - 17`. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test-without-building` is green. ** TEST EXECUTE SUCCEEDED **. 25 tests, 0 failures, 606.145 seconds.

An earlier full run of the same scheme failed only `ProgressJourneyTest`, because a blank goal is not an accessibility element. The assertion now requires that element to be absent. The green run is the one above. The Pixel suite finished before that iPhone run started.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

`WeightState.currentWeightLb` is the latest log, or 0. Logging sends `WeighIn` with the typed pounds. Weight settings opens the existing goal pages on a store with `returnAfterGoal`. A guest age or height of 0 uses the profile defaults so the suggestion can run. The logged pounds are the current weight. Next from the achievable page sets `goalReturned` and does not open Part 3. The screen then sends `SetGoal` with the goal, `storedTargetLb`, and `calorieBudget` already on the state. `replaceGoal` inserts one `WeightGoal` and updates `targetWeightLb` on the preference. There is no new table. Personal info shows the stored gender, age, and height and does not edit them.

`HomePlaces`, `StartRoute`, and `StartScreen` pass Progress in. Those files are not under this task's Owns. The decision names them. The page title stays Progress, so the five-place journey still reads it. Activities stays a later task.
