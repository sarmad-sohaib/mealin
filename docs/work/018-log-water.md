# 014 Log water

Task 014. The work log is `docs/work/018-log-water.md`. `docs/work/016-lets-go-chunk.md` and `docs/work/017-platform-seams.md` were not edited.

The store loads the nine containers, selects one, and logs that container's millilitres on the injected clock's UTC day. `WaterState` is immutable and is exposed as a `StateFlow`. The goal read is 0. `SqlDelightWaterRepository` is a separate type. `WaterStore` does not import it.

Decision: `docs/decisions/2026-11-30-water-log-date-is-utc.md`.

## Committed

- `45a8359e5d8732a0a051eb5251d8c2c8b184b8ee` Mark task 014 in progress. Regenerated `docs/BOARD.md`.
- `a66349dc9c20a41bbca1202022b39cb0f17ba4a5` Add the failing water store test. No store in that commit.
- `5f108e25b351c8048e104987dee0ca7f93c12160` Record that a water log date is the clock's UTC day. Regenerated `docs/decisions/INDEX.md`.
- `822050575a12a5d346148a18544c58e37d04a645` Seed nine water containers and log the selected one.

## Checks

`./gradlew :sharedLogic:compileAndroidHostTest` failed on `a66349dc9c20a41bbca1202022b39cb0f17ba4a5` before that commit. The compiler reported unresolved `WaterStore`, `WaterContainer`, `WaterIntent`, and `WaterRepository` in `WaterStoreTest.kt`. BUILD FAILED in 4s.

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` is green on `822050575a12a5d346148a18544c58e37d04a645`. BUILD SUCCESSFUL in 46s. `testAndroidHostTest` ran 57 tests, 0 failures: `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `ArchitectureFitnessTest` 5, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyAndroidTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 52 tests, 0 failures: `WaterDatabaseTest` 3, `WaterStoreTest` 1, `PlatformSeamTest` 2, `CatalogSchemaTest` 3, `CatalogChecksumTest` 1, `CatalogCopyIosTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `CalorieBudgetTest` 5, `ActivityCaloriesTest` 7, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. A log of container 9 adds 800 ml. Migration from version 1 seeds the nine names and sizes. The UTC instant `2026-11-29T23:30:00Z` is stored as date `29112026`.

## Local choices

### `CatalogSchemaTest` migrates to version 1

Why. `1.sqm` makes `UserDatabase.Schema.version` 2. `Schema.create` runs the `.sq` files, so it creates `WaterContainer` and `WaterLog`. The old test called `Schema.create` and expected version 1 with no feature tables. `migrate` from 0 to 1 runs no `.sqm` body, so `WaterLog`, `MealFoodLog`, and `WeightLog` are still absent. Those three assertions stayed. The version assertion is now 2, which is the latest schema version. `User.sq` is still the comment-only version 1 file.

Other ways. Leave the test on `Schema.create` and expect the water tables. That would no longer prove migration 1 is empty. Delete the version assertion. The task said not to delete the assertions.

### The same CREATE and seed are in the `.sq` files and in `1.sqm`

Why. `Schema.create` executes unlabeled statements in the `.sq` files. `Schema.migrate` executes `1.sqm` when the old version is 1 and the new version is greater than 1. A fresh database and an upgrade from version 1 both need the tables and the nine rows.

Other ways. Put the statements only in `1.sqm` and set `deriveSchemaFromMigrations`. That edits `sharedLogic/build.gradle.kts`, which this task does not own, and `Schema.create` would then create the water tables. Put the statements only in the `.sq` files. An upgrade from version 1 would not create them.

### No foreign key to `User`

Why. `test.db` declares `FOREIGN KEY(userId) REFERENCES User(id)`. This migration does not create `User`. That table is task 017. A foreign key to a missing parent fails the seed insert when foreign keys are on. `WaterLog.containerId` still references `WaterContainer`, which this migration creates. The nine rows keep `userId` 9999. A log row uses user id 1, CalorieCounter `DEFAULT_USER_ID`.

Other ways. Create a `User` row in this migration. Task 017 owns the profile tables. Drop `userId` from both tables. The legacy rows have the column.

### Seed timestamps are the `test.db` values

Why. The task names the nine names and millilitre sizes and says the rows came from `test.db`. Each row's `createdAt`, `updatedAt`, and `date` are `1732789639020`. That container `date` is not a `ddMMyyyy` value. The log row's `date` is separate: `formatDateToInt` of the clock's UTC day.

Other ways. Store `0` for those integers, as the catalog fixture did when the task gave no timestamp. Write the container `date` with `formatDateToInt`. That would not be the row from `test.db`.

### The selected container starts at id 2

Why. `LogWaterIntakeUseCase` uses `getContainerId() ?: 2`. Id 2 is Small Glass, 250 ml. The selection stays in the store. There is no preferences table until task 017.

Other ways. Start with no selection and refuse to log. Start at id 1, the first seeded row.

### The goal read returns 0

Why. The task says to read the goal it is given and default it to 0, and not to invent 2000. `SqlDelightWaterRepository.goalMillilitres` returns 0. The store copies that onto `WaterState` and floors `remainingMillilitres` at 0.

Other ways. Pass the goal only as a constructor argument. Task 017 would have to change that constructor to write a stored goal. Add a preferences table in this migration. That table is task 017.

### A log stores the container id

Why. `WaterLog` in `test.db` has `containerId`, not a millilitre column. `WaterLogDao.getWaterConsumedByDate` sums `WaterContainer.containerSize` for that date. The migration test updates container 1 to 210 ml and reads that row back.

Other ways. Snapshot the millilitres onto `WaterLog`. An edit would not change a past total. Store only the millilitres and drop `containerId`. The legacy row is the container id.

### No indexes

Why. The queries filter `WaterLog.date` and order containers by id. The nine-row seed and one log do not need the legacy `userId` and `containerId` indexes.

Other ways. Copy `index_WaterLog_userId` and `index_WaterLog_containerId`. Add an index on `WaterLog.date`.
