# Weight rows are user database version 4

## Decision

Weight rows are the next user migration, `user/migrations/3.sqm`. The same `CREATE TABLE` statements are in `WeightLog.sq`, which is what `Schema.create` runs. `UserDatabase.Schema.version` is 4. `CatalogSchemaTest` asserts that version. Migrating from 0 to 1 still creates no weight table. Migrating from 3 to 4 creates `WeightLog` and `WeightGoal`.

`WeightGoal` stores the id, completion, target weight, goal string, activity level, calorie budget, target date, and the two timestamps. `WeightLog` stores the id, weight goal id, weight, the `ddMMyyyy` date, and the two timestamps. `WeightLog.weightGoalId` references `WeightGoal`. `GetWeightChangeWithTimeUseCase` has no members and no chart series.

A weigh-in timestamp is the injected clock's epoch milliseconds. The log `date` and a maintain goal's `targetDate` are `formatDateToInt` of that instant's UTC day. The store does not call `System.currentTimeMillis()`. The legacy optional timestamp is not an input. Updating the current weight fails when no log has a timestamp, and that path writes with the stored timestamp. A new weigh-in updates the log whose `updatedAt` falls on the clock's UTC day, and otherwise inserts. Success is a write count above 0. The goal id stored on the log is the id the caller passed. When the caller passes none, it is the latest goal id.

Goal completion sets `isCompleted` on the latest goal. Switching to maintain inserts a new incomplete `MaintainWeight` goal. It copies `activityLevel`, sets `targetWeight` from the latest log weight or 0, and copies `calorieBudget` from `UserPreference`. It does not call `calorieBudget`. Current BMI is `calculateBMIFromCmAndLbs` of `UserProfile.heightCm` and the latest `WeightLog.weight`. A missing profile or a missing log is a null argument to that function.

## Why

Task 024 is migration queue step 5. Meal rows are version 3, so the next file is `3.sqm`. `Schema.create` does not run `.sqm` files, so a new install and an upgrade from version 3 both need the tables. The legacy weigh-in returns failure when the update path has no timestamp, failure when the write count is 0, and success when the write count is positive. The goal id on that write is the one the caller passed. The clock decision forbids reading the system clock, and the water and meal logs already store the clock's UTC day. The maintain goal needs a calorie budget. That number is already stored on `UserPreference`. Recomputing it would use task 011's formula. BMI is task 010's function. The height and weight are the stored centimetres and pounds. `GetWeightChangeWithTimeUseCase` is empty in the legacy code and in the plan. Nothing is ported from it.

## Other ways

- Put `WeightLog` and `WeightGoal` in a new database, the way water left `UserDatabase`. The plan puts these tables in the user database, and a goal would then live in a fourth file.
- Leave `Schema.version` at 3 and put `CREATE TABLE` only in the `.sq` file. An existing version 3 file would not gain the tables on upgrade.
- Pass the maintain budget in from the caller, as `SetMaintainWeightUserCase` does, or copy the previous goal's budget. The task says to read the stored budget, and the stored onboarding budget is `UserPreference.calorieBudget`.

## Stood on

- `docs/PLAN.md` migration queue step 5.
- `docs/tasks/024-weight-and-weigh-in.md`.
- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`.
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`.
- `docs/decisions/2026-11-27-test-strategy.md`.
- `docs/decisions/2026-11-30-water-log-date-is-utc.md`.
- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`. User migration `2.sqm` makes `Schema.version` 3. The next file is `3.sqm`.
- `docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md`. `UserPreference.calorieBudget` and `UserProfile.heightCm` are already stored.
- CalorieCounter `WeightLog`, `WeightGoal`, `WeightLogDao`, `WeightGoalDao`, `WeightTrackerRepositoryImpl`, and `WeighInUseCase`.
- `calculateBMIFromCmAndLbs` in `sharedLogic` `nutrition`.

## Supersedes

None.
