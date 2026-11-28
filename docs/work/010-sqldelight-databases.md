# 010 SQLDelight databases

Task 008. The work log number is 010 because `docs/work/001` through `docs/work/008` already exist.

SQLDelight 2.4.1 opens the catalog schema and an empty user database. `commonTest` builds an in-memory catalog of the three fixture foods. It does not open `catalog/catalog.db`.

Decision: `docs/decisions/2026-11-29-common-test-in-memory-driver.md`.

## Committed

- `3abc5d5c29b6f059d644fc4442f9e29ad9216669` Mark task 008 in progress. Regenerated `docs/BOARD.md`.
- `e740b47b5322410514010f2b95f1d0ab80886f8e` Record the in-memory SQLDelight driver for commonTest.
- `34a975e754383a9e815df909608c8e6a0916aaf5` Fail the catalog schema test before the SQLDelight files exist.
- `554981eca5fecb7825e2acf19eafc4cd579e4ea5` Pass the catalog schema test with SQLDelight databases.

## Checks

- `./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `34a975e754383a9e815df909608c8e6a0916aaf5`. `compileAndroidHostTest` and `compileTestKotlinIosSimulatorArm64` both failed. The compiler reported unresolved `CatalogDatabase`, `UserDatabase`, `inMemorySqlDriver`, and `app`. That commit has no `.sq` files. BUILD FAILED in 2s.
- The same command is green on `554981eca5fecb7825e2acf19eafc4cd579e4ea5`. BUILD SUCCESSFUL in 6s. `testAndroidHostTest` ran 10 tests, 0 failures: `CatalogSchemaTest` 3, `ArchitectureFitnessTest` 5, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 5 tests, 0 failures: `CatalogSchemaTest` 3, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. Food id 2 is 89 kcal. `banana` returns food id 2. User schema version is 1 and `WaterLog`, `MealFoodLog`, and `WeightLog` are absent.

## Local choices

### SQLDelight 2.4.1

Why. Maven metadata for `app.cash.sqldelight:gradle-plugin` lists 2.4.1 as the latest release, published 2026-10-06. The 2.4.1 tag builds with Kotlin 2.3.10. GitHub issue 6391 applies that plugin with this repo's Kotlin 2.4.21. The unreleased changelog has no newer release.

Other ways. SQLDelight 2.4.0, published 2026-09-17. SQLDelight 2.3.2, the last published 2.3 release.

### The fixture runs the content-sync triggers

Why. SQLDelight 2.4.1 reports `No table found with name OLD` and `No table found with name NEW` for the four triggers in `scripts/export-catalog.sh`. `FOR EACH ROW` does not change that. The `sqlite-3-44` dialect reports the same errors. `Catalog.sq` keeps the tables and the FTS4 definition (`tokenize=unicode61`, `content=Food`, `prefix='2,3'`). The fixture executes those four trigger statements, inserts the three foods, then runs `INSERT INTO FoodFTS(FoodFTS) VALUES('rebuild')`.

Other ways. Leave the triggers in `Catalog.sq`. Generation fails. Wait for an unpublished SQLDelight that resolves `OLD` and `NEW`.

### The banana query is SQL in the test

Why. SQLDelight 2.4.1 fails to compile `SELECT docid` and `SELECT rowid` from `FoodFTS` with `MATCH` (`Failed to compile SqlCompoundSelectStmtImpl`). Task 020 owns the search ranking file. The test runs `SELECT rowid FROM FoodFTS WHERE FoodFTS MATCH ?` and checks that food id 2 is in the result. It does not assert order.

Other ways. Generate a query that selects `name`. That returns names, not food ids. Join `Food` to `FoodFTS`. The compiler still has to compile the `MATCH` query.

### Fixture timestamps are 0

Why. `createdAt` and `updatedAt` are `NOT NULL`. The task file does not give values. `0` satisfies the columns. The calorie and search assertions do not read them.

Other ways. Copy the timestamps for food ids 2, 3, and 4 from `catalog/catalog.db`. Make the columns nullable. That would not match the exported schema.

### User migration 1 is a comment in `User.sq`

Why. SQLDelight treats the `.sq` file as version 1. A comment-only file generates `Schema.version` 1 and a `create` that runs no statements, so the three feature tables are absent. SQLDelight 2.4.1 does not emit `PRAGMA user_version` for the catalog schema either, so the test asserts `Schema.version` and `sqlite_master`.

Other ways. Add an empty `1.sqm`. That migrates from version 1 to version 2, which is the next Lane C migration. Add a dummy table so `create` has a statement. That table is not in this task.
