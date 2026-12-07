# 062 Open the databases

Task 033. The installed apps open `catalog.db` and the empty user databases.

Water on the start screen reads `SqlDelightWaterRepository`. Food search and meal log read `SqlDelightFoodSearch` and `SqlDelightMealLogRepository`. The catalog is copied with `openReadOnlyCatalog`. `user.db` and `water.db` are created with the SQLDelight schemas. There is no new `expect`/`actual`. Android opens the writable files with `SQLiteDatabase`. iOS opens them with `sqlite3_open_v2`. `PRAGMA user_version` is stored after create, and a `PRAGMA` assignment is executed as a write.

The journey searches `banana medium 7 8 long`. The first hit is `Banana, Medium, 7" - 7 7/8" Long`, food id 2, whose catalog calorie column is 89. Logging one Each serving stores 105 kcal, because that serving's gram weight is 1.18 and the shared calculation is `89 * 1.18`. The screen shows that stored number. It does not calculate it.

## Committed

- `5469ff7` The product plan and task 033 set to In progress.
- `bb3aff8` The failing journeys. No database opener in that commit.
- `283bc21` The opener, the water and food wiring, and the scroll to Bookmarks.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test --offline` is green. BUILD SUCCESSFUL in 2m 10s.

`ANDROID_SERIAL=emulator-5554 ./gradlew :androidApp:connectedDebugAndroidTest --offline` is green on MealIn_Unlocked. BUILD SUCCESSFUL in 2m 9s. The runner printed `Starting 12 tests` and `Finished 12 tests`. 0 skipped, 0 failed. An earlier run of the same production code, before the Bookmarks row was scrolled into view, failed only `JourneysTest.bookmarkStubAppearsBeforeTheDetail` because the nine containers push that control off the screen. `loggedWaterIsStillThereAfterRestart` and `logsBananaFromWaterWhileRecipesStayOffline` passed on that run, on the emulator and on the Pixel 6a.

`xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosAppUITests -destination 'platform=iOS Simulator,id=4E59DF84-C43F-4459-8A5B-CB52EFAD7531' test` is green. ** TEST SUCCEEDED **. 12 tests, 0 failures, 155.499 seconds.

## Device

Android journeys ran on MealIn_Unlocked, `emulator-5554`. iOS journeys ran on the iPhone 17 simulator `4E59DF84-C43F-4459-8A5B-CB52EFAD7531`. No Firebase App Distribution. No TestFlight.

## Local choices

The writable drivers reuse `CatalogSqlDriver` instead of adding the SQLDelight Android and native driver artifacts. `sharedLogic/build.gradle.kts` is outside this task's Owns list, and the catalog connection already speaks SQLDelight. A `PRAGMA` that assigns a value is a write. Treating every `PRAGMA` as a query left `user_version` at 0, so the next launch tried to create tables that were already there.
