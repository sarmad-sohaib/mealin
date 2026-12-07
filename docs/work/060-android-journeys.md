# 060 Android journeys

Task 032a. The work log is `docs/work/060-android-journeys.md`. The earlier untracked notes were not edited.

The installed app starts on Water. Water now has Onboarding, Food, and Bookmarks. Each control replaces the one visible screen. Onboarding sends the store-test profile and Finish from the weeks step, then shows `calorieBudget` 1369. Food searches the fixture banana and logs it. The row shows the snapshot calories 89. Bookmarks send `BookmarkIntent.Bookmark` for recipe 42 with the title `Listed oats`. A local recipe client waits, then returns the oat detail, so the stub title is on screen before `Oat bowl`.

Decision: `docs/decisions/2026-12-07-water-opens-onboarding-food-and-bookmarks.md`.

## Committed

- `bad6052` The decision, the regenerated index, the task Owns update, and the board. Status stays In progress.
- `c586dc2` `JourneysTest` only. No screen in that commit.
- `0e2c8da` The water controls, the three routes, the onboarding step controls, the food query, the bookmark start control, and the local recipe client.

## Checks

`./gradlew :androidApp:compileDebugAndroidTestKotlin --offline` failed on `c586dc2`. The compiler reported unresolved `water_open_onboarding` at `JourneysTest.kt` line 31, plus `water_open_food`, `food_search`, `water_open_bookmarks`, and `bookmark_open`. BUILD FAILED in 6s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest` is green on the tree committed as `0e2c8da`. BUILD SUCCESSFUL in 1m 2s. The runner printed `Starting 11 tests on MealIn_Unlocked(AVD) - 16` and `Finished 11 tests on MealIn_Unlocked(AVD) - 16`. 11 tests, 0 skipped, 0 failed. The result file recorded `JourneysTest.finishesOnboardingFromWater` at 4.132 seconds, `JourneysTest.logsBananaFromWaterWhileRecipesStayOffline` at 4.174 seconds, and `JourneysTest.bookmarkStubAppearsBeforeTheDetail` at 2.194 seconds. The eight existing screen tests passed.

`connectedDebugAndroidTest` packages the debug app, so `assembleDebug` is green on that same run.

## Device

The Gradle runner used `MealIn_Unlocked` on `emulator-5554`. The USB Pixel was left alone. No Firebase App Distribution. No TestFlight.

## Local choices

### Fixture banana, not the bundled catalog

The food route uses an in-memory search that returns one hit named Banana for a banana query, and a meal log that returns calories 89, protein 1.09, fat 0.33, and carbohydrates 22.84. Opening `catalog.db` from the nav host would be a second catalog copy path. The task allows the fixture catalog.

### Serving 3 when nothing is logged

`FoodSearchHit` has no serving. The log control sends serving id 3 and quantity 1 for the first hit when `logged` is null. That is food id 2's first measurement. The new decision replaces the sentence that the control does nothing in that case.

### Local recipe client

`ktor-client-mock` was already in `gradle/libs.versions.toml`. The bookmark route uses `MockEngine`, waits 400 milliseconds, and returns the oat detail JSON from `BookmarkStoreTest`. The recipe and barcode engines on the network are not called from these three routes.

### Onboarding intents are queued

The weight step sends `SetWeightLb` and `SetWeightKg` from one tap. A channel applies them one at a time so the second write is not lost. Next on the weeks step sends `Finish`, because Weeks is the last step in `onboardingSteps` and `Next` does not leave it.
