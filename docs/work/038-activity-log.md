# 038 Activity log

Task 025. The work log is `docs/work/038-activity-log.md`. `docs/work/037-lets-go-chunk.md` was not edited.

A log stores the catalog activity id, the catalog level id, the duration, and the caller's timestamps. Burned calories are `activityCalories` for that level's MET, the duration, the log time, and the weight logs. A missing weight uses that function's 154 lb path. `ActivityDayBurn.calories` is `roundToInt` of the day's sum. The daily summary groups by activity, image, and `createdAt`, rounds each group, then adds the durations and the rounded calories. Health Connect is not added.

`HomeDayStore` is constructed only in `HomeDayStoreTest`. That test still passes `ZeroDayBurn`. There is no production call site, so this task does not invent one.

Decision: `docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md`.

## Committed

- `837e03ce9f1ba224d144b8e50aeb9e0ec62fdd60` Mark task 025 in progress. Regenerated `docs/BOARD.md`.
- `c5ac77309bcc8840a76eeafad8a71670716976b8` Record the activity log columns before the migration. Regenerated `docs/decisions/INDEX.md`.
- `665c8ae0183f51ddf1ae65bbecfc5f55d6fc61e5` Let this task own the catalog read and the schema-version assertions.
- `9d7bb4a7edc724b98eada5a19c988a2d0130b33a` Add the failing activity log outcomes. No repository or activity-log migration in that commit.
- `5a4c75df877e0892083560864e050a7a4d5361d0` Lock the daily summary to a per-log round. Still no repository or migration.
- `36b0950c9c8dc8514d7ad6637b266da63d62aa1f` Log an activity and sum the day with `activityCalories`. Migration `4.sqm` creates `activityLog`.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `9d7bb4a7edc724b98eada5a19c988a2d0130b33a`, before the repository and the activity-log migration existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `burnedCalories`, `ActivityDayBurn`, `activities`, `levels`, `delete`, `dailySummary`, `SqlDelightActivityLogRepository`, and `ActivityLogRepository` in `ActivityLogTest.kt`. `iosSimulatorArm64Test` did not finish because that compile failed the build. BUILD FAILED in 15s. `5a4c75df877e0892083560864e050a7a4d5361d0` only changed the summary durations in that same test. The production types were still absent.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `36b0950c9c8dc8514d7ad6637b266da63d62aa1f`. BUILD SUCCESSFUL in 42s. `testAndroidHostTest` ran 112 tests, 0 failures: `ActivityLogTest` 7, `ActivityCatalogAndroidTest` 1, `WeighInTest` 13, `HomeDayStoreTest` 8, `FoodSearchCatalogAndroidTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `CatalogCopyAndroidTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 107 tests, 0 failures: `ActivityLogTest` 7, `ActivityCatalogIosTest` 1, `WeighInTest` 13, `HomeDayStoreTest` 8, `FoodSearchCatalogIosTest` 1, `SearchRankingTest` 1, `MealLogSnapshotTest` 2, `CatalogSchemaTest` 3, `CatalogCopyIosTest` 3, `CatalogChecksumTest` 1, `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `OnboardingStoreTest` 3, `SettingsStoreTest` 12, `RecipeStoreTest` 6, `FoodRecognizerTest` 1, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Architecture fitness is an Android host test, so it is not in the simulator count. One MET for 60 minutes at 100 lb returns `activityCalories` for those inputs. No weight row returns `activityCalories` with an empty weight list. A 60-minute log and a 3-minute log at different timestamps on the same UTC day sum to duration 63 and to the sum of the two rounded products. The real catalog lists 198 activities.

## Local choices

### No production call passes `ActivityDayBurn`

Why. `HomeDayStore` is constructed only in `HomeDayStoreTest`, and that test asserts `ZeroDayBurn` returns 0. `SharedGraph`, the apps, and the nav hosts do not construct it. The task says to replace the argument only where a production call already passes `ZeroDayBurn`, and not to invent the call site.

Other ways. Construct `HomeDayStore` in `SharedGraph` and pass `ActivityDayBurn`. That edits a file this task does not own, and tasks 023a and 023b own the screens. Skip `ActivityDayBurn`. The home port would stay at 0, and the tests would have no `DayBurn` outcome.

### The 198-activity assertion is opened by the host test and the simulator test

Why. `commonTest` cannot set `hostCatalogOpener`. The shared assertion is `assertRealCatalogLists198Activities` in this package. `ActivityCatalogAndroidTest` and `ActivityCatalogIosTest` open the repo catalog and call it. The three-food fixture inserts no activities, so the fixture test inserts Bicycling and Yoga into the test database.

Other ways. Call task 009's `assertInstalledCatalogMatchesTheExport`. That re-runs the checksum and food checks, and the task says to prefer a new test. Add an `expect`/`actual` opener. A new `expect`/`actual` fails the fitness test.

### The catalog list query is not named `activities`

Why. A query named `activities` is generated as the `activities` table row. That row has `categoryId` and `imageId`, not `categoryName` and `imageData`. `:sharedLogic:compileAndroidMain` failed on that constructor. The query is `catalogActivities`, so the generated row keeps the joined category name and the image.

Other ways. Select `a.*` and look up the category in Kotlin. That splits one catalog read into a query per row. Cast the table row. The table row does not contain the joined columns.

### A missing level MET contributes 0

Why. `activityCalories` takes a `Double`. `activityLevels.mets` is nullable, and the exported catalog has no null MET. Adding 0 does not change the day's sum. The tests insert the level they burn.

Other ways. Skip a null MET the way SQL `SUM` skips null. Throw when the level is missing. The logged row would then fail instead of contributing nothing.

### `DayBurn`'s date int is matched with `date()` at UTC midnight

Why. `DayBurn.calories` takes the `ddMMyyyy` date. The legacy filter is `date(createdAt / 1000, 'unixepoch')`. Parsing that date int to UTC midnight lets the same `date()` comparison select the day. `CAST` keeps the bound value an integer, as the weight day query does.

Other ways. Load every log and compare `formatDateToInt`. That reads other days to throw them away. Add a `date` column on `activityLog`. The legacy table has no date column.

### `WeighInTest` asserts schema version 5

Why. `UserDatabase.Schema.version` is the latest version, not the version a single migrate call stops at. After `4.sqm` the constant is 5. The weigh-in test still migrates from 3 to 4 and checks that `WeightLog` and `WeightGoal` appear. Only that constant changed.

Other ways. Leave the assertion at 4. The suite would fail. Read `PRAGMA user_version` after the weight step. That rewrites more of task 024's test than the constant.

### The Android host opener is copied into this test

Why. `FoodSearchCatalogAndroidTest` keeps `HostCatalogConnection` private. This task does not edit that file. The activity catalog test needs the same read-only open of `catalog/catalog.db`.

Other ways. Make that adapter public and call it from this package. That edits the food-search test. Open the file with `JdbcSqliteDriver`. That is a second driver, and the catalog decision already uses `BundledSQLiteDriver` for the host test.
