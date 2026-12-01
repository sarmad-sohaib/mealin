# Profile rows are user database version 2

## Decision

User migration 1 stays the empty `User.sq` file. The profile migration is `1.sqm`, so `UserDatabase.Schema.version` is 2. That file creates `UserProfile` and `UserPreference`. The same `CREATE TABLE` statements live in the `.sq` files, which is what `Schema.create` runs. `UserProfile` stores height, age, gender, and the current `AverageDay` activity level. `UserPreference` stores the weight, water, and height units, the language code, the calorie budget, the water target, and the target weight. This migration does not create `WeightLog`, `WeightGoal`, or an activity-level history table. `CatalogSchemaTest` proves migration 1 is still empty by migrating from version 0 to version 1. It asserts `Schema.version` is 2.

## Why

Task 017 owns the next user-database migration after 014. Water lives in `WaterDatabase`, so the user schema is still version 1 and the next file is `1.sqm`. `Schema.create` does not run `.sqm` files. A fresh database and an upgrade from version 1 both need the tables, so the statements are in both places. The activity level is the current value on the profile, not a history of rows. `WeightLog` and `WeightGoal` belong to a later migration. The existing schema test called `Schema.create` and expected version 1. After `1.sqm`, `Schema.create` builds version 2, so the empty step is `migrate` from 0 to 1.

## Other ways

- A separate profile database, the way water was moved out of `UserDatabase` so version 1 could keep calling `Schema.create`. The task says the profile tables go in `UserDatabase`.
- Put the `CREATE TABLE` statements only in new `.sq` files and leave the schema at version 1. `Schema.create` would make the tables, and an existing version 1 file would not gain them on upgrade.

## Stood on

- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`
- `docs/tasks/017-onboarding-store.md`. The migration creates those profile and preference fields and does not create `WeightLog`. The current activity level is stored on the profile.
- `docs/tasks/008-sqldelight-databases.md`. User migration 1 creates no feature tables.
- `docs/tasks/024-weight-and-weigh-in.md`. That task creates `WeightLog` and `WeightGoal`.
- The user schema on `master` is version 1. `WaterDatabase` holds the water tables.

## Supersedes

None.
