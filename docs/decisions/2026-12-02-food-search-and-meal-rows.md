# Search lives on the catalog database and meal rows are user version 3

## Decision

`Search.sq` is `sharedLogic/src/commonMain/sqldelight/catalog/com/sarmad/mealin/db/Search.sq`. `CatalogDatabase` compiles `sqldelight/catalog`. The task named `sqldelight/com/sarmad/mealin/db/Search.sq`, and that directory is not a source set.

Meal rows are the next user migration, `user/migrations/2.sqm`. The same `CREATE TABLE` statements are in `MealLog.sq`, which is what `Schema.create` runs. `UserDatabase.Schema.version` is 3. `CatalogSchemaTest` asserts that version. Migrating from 0 to 1 still creates no meal table.

`MealLog`, `MealFoodLog`, and `RecentFood` use the legacy columns. `MealFoodLog.mealId` references `MealLog`. `foodId` and `servingID` are integers and have no foreign key. `RecentFood` is created and is not filled by a search or a log. No listed use case inserts that row.

The quantity stored on `MealFoodLog` is the quantity passed into task 010's functions. The serving id is the measurement id passed in. Calories, protein, fat, and carbohydrates are those functions applied to the catalog row at log time. A logged meal's `date` is `formatDateToInt` of the injected clock's UTC day. `createdAt` and `updatedAt` are that instant's epoch milliseconds. The meal type is stored lowercase. The user id is 1.

The real catalog check calls `openReadOnlyCatalog`. `commonTest` cannot install the Android host opener. The host test and the simulator test each open the repo file and call the shared assertion. That assertion asks the search for at most 1000 rows.

## Why

Search reads `Food` and `FoodFTS`, which are catalog tables. SQLDelight compiles a file only when it sits in a database source set. Putting meal tables in `UserDatabase` is the migration queue: profile is version 2, and this task is the next file. `Schema.create` does not run `.sqm` files, so a new install and an upgrade from version 2 both need the tables. `foodId` cannot reference `catalog.db`. `RecentMealDao.insertRecentMeal` has no caller, so the table exists and stays empty. Shared code cannot read the platform time zone. The water log already stores the clock's UTC day, and a meal logged from the same clock uses that day. `LogMealUseCase` lowercases the meal type and writes `DEFAULT_USER_ID`, which is 1. The host test opens the catalog with `BundledSQLiteDriver` only after that test sets `hostCatalogOpener`. A `commonTest` source cannot set an Android-only opener and still compile for the simulator. Food id 2 is result 173 for `banana` on the exported catalog, so a 1000-row page includes it without reading every food name.

## Other ways

- Add `src/commonMain/sqldelight` as a second `CatalogDatabase` source directory and keep `Search.sq` at the path the task named. That edits `sharedLogic/build.gradle.kts`, which this task does not own.
- Put meal tables in a new `MealDatabase`, the way water left `UserDatabase`. The plan puts meal logs in the user database, and a day's meals would then live in a third file.
- Pass the calendar date in from the app and let each platform format its local day. The two apps could store different dates for one instant, and the store would no longer own the day the clock decision assigns to a meal row.

## Stood on

- `docs/decisions/2026-11-27-offline-catalog-and-logs.md`. `foodId` is a logical id. The meal row keeps the macro snapshot.
- `docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md`. User migration `1.sqm` makes `Schema.version` 2. The next file is `2.sqm`.
- `docs/decisions/2026-11-30-water-log-date-is-utc.md`. A log date is the injected clock's UTC day.
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`. The store does not read the system clock or the platform zone.
- `docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md`. The host test and the simulator test open the repo catalog.
- `docs/PLAN.md` migration queue step 4, and the three-food fixture in `docs/tasks/008-sqldelight-databases.md`.
- CalorieCounter `SearchDao.searchFoodPage`, `FoodSearchQueryBuilder`, `LogMealUseCase`, `MealLog`, `MealFoodLog`, and `RecentFood`.
- On the three-food fixture, `banana` ranks `Banana chips` (rank 1, length 12), then `Banana, Medium, 7" - 7 7/8" Long` (rank 1, length 32), then `Smoothie, banana` (rank 3, length 16). `OFFSETS` for the smoothie is `0 0 10 6`, so the rank-1 offset rule does not apply.

## Supersedes

None.
