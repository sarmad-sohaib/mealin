# 084 Catalog search speed

Task 066. The Add screen still asks for 10 foods. `Search.sq` ranks the FTS match and applies a window limit before the serving join. `SqlDelightFoodSearch` walks those windows, drops the same duplicate foods, and stops when the requested unique page is full. `FoodLogStore` runs that search on the IO dispatcher passed into the constructor.

## Committed

- `19ff9a3` The task is In progress. The decision records the windowed match, the unique-page walk, and the IO hop before the code. Owns now names the Android Add factory, the fixture food route, and the iOS FoodLog constructors, because production has to pass that dispatcher.
- `615c352` The failing catalog timing test. The shipped catalog still has to return the measured banana ids. `FoodLogStore` did not yet take the IO dispatcher, so the new dispatcher test did not compile.
- `7a2a124` Catalog search pages the ranked match before the serving join, and `FoodLogStore` hops that search onto the passed dispatcher.
- This commit records the checks.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --rerun-tasks` is green. BUILD SUCCESSFUL in 50s. `testAndroidHostTest` ran 177 tests, 0 failures. `iosSimulatorArm64Test` ran 172 tests, 0 failures. `SearchRankingTest` still orders the three-food fixture as ids 3, 2, 4. `FoodLogStoreSearchDispatcherTest` passed on the Android host and on `iosSimulatorArm64`. `FoodSearchCatalogAndroidTest.bananaFirstPageStaysInsideBudget` passed in 0.369s, including the warmup search. `FoodSearchCatalogIosTest.bananaFirstPageStaysInsideBudget` passed in 1.44s. Both catalog tests still require banana ids `568`, `15713`, `25002`, `25971`, `46119`, `46697`, `69733`, `71882`, `72787`, `73920`. The budget is 3253ms, the host duration measured on `catalog/catalog.db` before the SQL change.

The failing test commit ran `./gradlew :sharedLogic:testAndroidHostTest`. That run failed because `FoodLogStore` had no `io` parameter. The timing assertion alone could still pass on the old query, because the budget is that query's measured duration.

`./gradlew :androidApp:assembleDebug` is green. BUILD SUCCESSFUL.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'generic/platform=iOS Simulator' -configuration Debug build` is green. ** BUILD SUCCEEDED **.

This task's Done when list is the two shared Gradle commands. It is not a screen or journey task, so no emulator or iOS Simulator UI run was required. No Firebase App Distribution. No TestFlight.

## Local choices

A later page still starts at the first ranked window. The unique-page offset is not a ranked-row offset, because duplicate catalog rows collapse. The walk stops when `offset + limit` unique groups are full, then drops `offset`. Jumping to ranked offset 10 would skip or repeat foods when duplicates sit in the first window. The other way was to keep a match cursor from the previous page. The search API still takes `offset` and `limit`, and it does not keep that cursor.

The Owns list gained `androidApp/src/main/kotlin/com/sarmad/mealin/foodlog/`, `MealNavHost.kt`, and `iosApp/iosApp/FoodLog/`. Swift does not receive the Kotlin default for `io`, so those constructors pass `IosEngineKt.iosIoDispatcher()`. Android Add and the fixture food route pass `Dispatchers.IO`. Existing shared tests keep the `Dispatchers.Unconfined` default.

The catalog timing test lives in `commonTest` and is called from the existing host and simulator catalog test classes. Those classes already open the repo `catalog.db`. A new host test class would have repeated the private catalog connection.

Closes #66
