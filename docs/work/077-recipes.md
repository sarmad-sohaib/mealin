# 077 Recipes

Task 048. The Recipes tab reads Forkue. See all shows every row. Opening a row loads the card. Bookmark writes the title first, then the card. Restart still shows that title. The screens do not keep cooking steps.

## Committed

- `10672f7` The Forkue decision. The list is `open/v1/index.json`. The card is `open/v1/recipes/{id}.json`. `Bookmark.id` becomes text in migration `7.sqm`.
- `04f3ba1` The failing journeys. The store still read the old filter path and an integer id, so those tests did not compile.
- `31fb2aa` The Forkue list, the card, and the text bookmark id. The iOS SQLite connection stays locked for one statement.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `31fb2aa`. BUILD SUCCESSFUL in 40s. `testAndroidHostTest` ran 169 tests, 0 failures, 40 files. `iosSimulatorArm64Test` ran 164 tests, 0 failures, 39 files. `RecipeStoreTest` is 4 tests and 0 failures on both. `BookmarkStoreTest` is 8 tests and 0 failures on both. `CatalogSchemaTest` is 3 tests and 0 failures on both.

`ANDROID_SERIAL=26091JEGR12275 ./gradlew :androidApp:connectedDebugAndroidTest` is green. BUILD SUCCESSFUL in 3m 50s. The runner printed `Finished 32 tests on Pixel 6a - 17`. 0 skipped, 0 failed.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green on `31fb2aa`. ** TEST SUCCEEDED **. 32 tests, 0 failures, 846.907 seconds. `RecipeJourneyTest` passed in 32.513 seconds. `PlanJourneyTest.testMaintainSkipsPredictedWeightAndTheButtonOpensToday` passed in 45.597 seconds. `ActivityJourneyTest` passed in 35.882 seconds.

The first full iOS scheme run failed three tests. `RecipeJourneyTest` stopped on two `recipe-ingredient` rows. `ActivityJourneyTest` tapped Activities after restart and stayed on Today. `PlanJourneyTest.testMaintainSkipsPredictedWeightAndTheButtonOpensToday` crashed with `EXC_BAD_ACCESS` in SQLite. A second plan run crashed the same way, in `HomeDayStore.read` on a background queue. After the lock and the pinned SQL bytes, the plan test passed, then the full scheme passed.

## Device

Android journeys ran on the connected Google Pixel 6a, serial `26091JEGR12275`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The tab shows the first eight index rows. See all shows every row. The page title stays Recipes. `HomePlaces`, `StartRoute`, and both `StartScreen` files pass the screen in. Those files are outside Owns. The Forkue decision names them. Copy is in `strings_recipes.xml` and the recipe keys of `Localizable.strings`.

The journey sets `mealin.recipes.local` on Android and `-RecipesLocal` on iOS. `localForkueClient` answers `example.test` and waits 3 seconds on the shrimp card, so the bookmark title is visible with no calories, then 550. A launch without the flag calls `https://forkue.com`. The stored bookmark keeps the card title, minutes, calories, ingredients, diet, and image. It does not keep cooking steps.

iOS `staticTexts[identifier]` fails when two ingredients share `recipe-ingredient`. The journey reads the first match. Android already read the first node. The first ingredient is `12 oz linguine, dried`. The first diet label is `pescatarian`.

Equal `createdAt` values sort by text id descending, so `recipe-b` is before `recipe-a`.

`IosSqliteConnection` holds one lock from `prepare` until the statement closes, and `prepare` pins the SQL bytes. Task 047 recorded the same SQLite crash. This task's plan journey crashed twice, and the recipes screen reads the user database when Today opens. The decision is `docs/decisions/2026-12-15-ios-sqlite-stays-locked-for-one-statement.md`.
