# 061 iOS journeys

Task 032b. The work log is `docs/work/061-ios-journeys.md`. The earlier untracked notes were not edited.

The installed app starts on Water. Water now has Onboarding, Food, and Bookmarks. Each control replaces the one visible screen. Onboarding sends the store-test profile and Finish from the weeks step, then shows `calorieBudget` 1369. Food searches the fixture banana and logs it. The calorie line is 89 kcal. Bookmarks send `BookmarkIntent.Bookmark` for recipe 42 with the title `Listed oats`. `localRecipeEngine` waits 1500 milliseconds, then returns the oat detail, so the stub title is on screen before `Oat bowl`.

Decision: `docs/decisions/2026-12-07-water-opens-onboarding-food-and-bookmarks.md`.

## Committed

- `bea26e5` The decision, the regenerated index, the task Owns update, and the board. Status stays In progress.
- `8e16969` `JourneysTest` only. No screen in that commit.
- `8e7bb22` The water controls, the three routes, the onboarding step controls, the banana search filter, the bookmark start control, and the local recipe engine.
- `7e9217e` Merge of master after task 032a. The board was regenerated.

## Checks

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` failed on `8e16969`. The suite ran 11 tests with 6 failures in 116.219 seconds. `JourneysTest.testBookmarkStubAppearsBeforeTheDetail` failed at `JourneysTest.swift:55` because `waterOpenOnboarding` did not exist, then failed to tap `waterOpenBookmarks`. The same missing button failed `testFinishesOnboardingFromWater` and `testLogsBananaFromWaterWhileRecipesStayOffline`. The eight existing screen tests passed. ** TEST FAILED **.

The same command on the wiring, before the stub wait was long enough, failed one test. `JourneysTest.testBookmarkStubAppearsBeforeTheDetail` at `JourneysTest.swift:44` expected `Listed oats` and found `Oat bowl`. `testFinishesOnboardingFromWater` passed in 13.908 seconds. `testLogsBananaFromWaterWhileRecipesStayOffline` passed in 10.273 seconds. The eight existing screen tests passed.

The same command after the 1500 millisecond wait succeeded. ** TEST SUCCEEDED **. 11 tests, 0 failures, 98.531 seconds. `JourneysTest.testBookmarkStubAppearsBeforeTheDetail` 9.609 seconds, `testFinishesOnboardingFromWater` 14.270 seconds, `testLogsBananaFromWaterWhileRecipesStayOffline` 9.774 seconds. The eight existing screen tests passed.

`./gradlew :sharedLogic:iosSimulatorArm64Test` is green. BUILD SUCCESSFUL in 41s.

## Device

The UI tests ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

### The banana search ignores every other query

`FixedFoodSearchRepository` returns the banana hit only when the query contains `banana`. The logged row is still the fixture snapshot: food id 2, serving id 3, calories 89.

### The recipe client lives in iosMain

Swift cannot build a Ktor mock engine on its own. `localRecipeEngine` is the mock client, and `makeBookmarkStore` uses it. The recipe screen still uses `iosHttpEngine`. The mock artifact was already in `gradle/libs.versions.toml`. `iosMain` only adds that dependency.
