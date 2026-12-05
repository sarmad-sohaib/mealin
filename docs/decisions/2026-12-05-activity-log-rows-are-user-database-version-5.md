# Activity log rows are user database version 5

## Decision

Activity logs are the next user migration, `user/migrations/4.sqm`. The same `CREATE TABLE` and the two indexes are in `ActivityLog.sq`, which is what `Schema.create` runs. `UserDatabase.Schema.version` is 5. `CatalogSchemaTest` asserts that version. Migrating from 0 to 1 still creates no `activityLog` table. Migrating from 4 to 5 creates `activityLog`.

`activityLog` stores the id, `activityId`, `activityLevelId`, `durationMinutes`, `createdAt`, and `updatedAt`. `activityId` and `activityLevelId` are logical ids of catalog rows. The table does not declare a foreign key. Activities, categories, and levels stay in the catalog. The log does not store a MET, a weight, or a calorie product. Indexes on `activityId` and `activityLevelId` match the legacy entity. `durationMinutes`, `createdAt`, and `updatedAt` are not null. The two ids are not null. `createdAt` and `updatedAt` are the epoch milliseconds the caller passes. The table does not default them to `System.currentTimeMillis()`.

Burned calories for a log are `activityCalories` of the level's MET, the log duration, the log `createdAt`, and the `WeightLog` rows. A missing weight uses that function's 154 lb path. The day's total is the sum of those results. `ActivityDayBurn.calories` is `roundToInt` of that sum, which is what `GetTotalCaloriesBurnedForTodayUseCase` returns. The daily summary groups by activity, image, and `createdAt`, rounds each group's sum, then adds the durations and the rounded calories. Health Connect is not a column and not a term.

## Why

Task 025 is migration queue step 6. Weight rows are version 4, so the next file is `4.sqm`. `Schema.create` does not run `.sqm` files, so a new install and an upgrade from version 4 both need the table. The legacy `ActivityLog` columns are those six fields, and the legacy indexes are on the two ids. SQLite cannot enforce a foreign key into `catalog.db`. The MET stays on `activityLevels`. Task 012 already owns the product, and this task calls it. The total use case rounds the day's sum once. The summary query rounds each group. The clock decision forbids a system-clock default. The no-store decision leaves Health Connect out.

## Other ways

- Store the calorie product on the log row. A later weight would not change that day, and the legacy query recomputes from the MET and the weight logs.
- Put `activityLog` in the catalog database so the activity foreign keys can be declared. Replacing `catalog.db` would delete the user's exercise logs.
- Keep the ids nullable and default the timestamps to `System.currentTimeMillis()`, as the Room entity does. The catalog is a different file, and the clock decision forbids that default.

## Stood on

- `docs/PLAN.md` migration queue step 6.
- `docs/tasks/025-activity-log.md`.
- `docs/decisions/2026-11-27-offline-catalog-and-logs.md`. `foodId` is a logical id. The same split applies to `activityId`.
- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`.
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`.
- `docs/decisions/2026-11-27-no-store-and-health-services.md`.
- `docs/decisions/2026-11-27-test-strategy.md`.
- `docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md`. User migration `3.sqm` makes `Schema.version` 4. The next file is `4.sqm`.
- `docs/decisions/2026-12-05-home-day-reads-through-ports.md`. `DayBurn.calories` is the burned total for one `ddMMyyyy` date. `ZeroDayBurn` is the adapter this task replaces when a production call site exists.
- `docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md`. The 198-activity read opens the repo catalog from the host test and the simulator test.
- CalorieCounter `ActivityLog`, `ActivitiesDao.getAllActivities`, `getActivityLevelsForActivity`, `insertActivityLog`, `deleteLoggedActivity`, `getDailyActivitiesSummary`, and `getTotalCaloriesBurnedForToday`.
- `activityCalories` in `sharedLogic` `activitycalories`.

## Supersedes

None.
