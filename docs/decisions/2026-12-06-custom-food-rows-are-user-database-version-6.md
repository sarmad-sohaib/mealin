# Custom food rows are user database version 6

## Decision

Custom foods and custom meals are the next user migration, `user/migrations/5.sqm`. The same `CREATE TABLE` statements are in the user `.sq` files, which is what `Schema.create` runs. `UserDatabase.Schema.version` is 6. `CatalogSchemaTest` asserts that version. Migrating from 0 to 1 still creates no custom-food table. Migrating from 5 to 6 creates the tables.

`CustomFood` stores the catalog `Food` columns. The id is not autoincrement. It is the value the injected `IdGenerator` returns. An id below 100001 fails the insert, so catalog ids 1 through 100000 stay untouched. `imageId` is a logical id and has no foreign key. `createdAt` and `updatedAt` are the epoch milliseconds the caller passes. The table does not default them to `System.currentTimeMillis()`. `userId` is not null and is not defaulted to 9999.

`CustomFoodMeasurement` stores a serving on that food: `foodId`, `unitName`, `unitNamePlural`, `quantity`, `gramWeight`, and `abbreviation`. `foodId` references `CustomFood`.

`CustomNutrientMacros`, `CustomNutrientMinerals`, `CustomNutrientVitamins`, and `CustomNutrientFattyAcids` store the columns of the catalog nutrient tables. Each `foodId` references `CustomFood`. The rows are inserted only when that custom food exists. `NutrientOtherCompounds` is not created.

`CustomMeal` stores `mealName`, `mealType`, `isScan`, and `imageId`. `imageId` is a logical id and has no foreign key.

`CustomMealFood` stores a food the way `MealFoodLog` does. The columns are `foodId`, `servingID`, `quantity`, `calories`, `protein`, `fat`, `carbohydrates`, `createdAt`, `updatedAt`, and `date`. `quantity` is the quantity passed into the task 010 functions. Calories, protein, fat, and carbohydrates are those functions applied to the catalog row at save time. `date` is `formatDateToInt` of the injected clock's UTC day. `createdAt` and `updatedAt` are that instant's epoch milliseconds. `customMealId` references `CustomMeal`. `foodId` and `servingID` have no foreign key. A later catalog edit leaves the stored macros in place.

The user tables are not named `Food`, `FoodMeasurement`, or `NutrientMacros`. `CatalogDatabase` and `UserDatabase` share the package `com.sarmad.mealin.db`, and those names are already catalog tables.

## Why

Task 026 is migration queue step 7. Activity logs are version 5, so the next file is `5.sqm`. `Schema.create` does not run `.sqm` files, so a new install and an upgrade from version 5 both need the tables. Catalog ids 1 through 100000 are already logical `foodId`s. An autoincrement that starts at 1 would reuse them. The generator makes an id of 50 fail in a test. The catalog file is read-only, so a user food cannot be inserted there. Legacy custom meal foods store the food id, the serving, and the quantity, and the detail query recomputes macros from `Food`. A catalog edit would change a meal the user already saved. A meal log already stores the macro snapshot, and a custom meal food stores that same snapshot. SQLite cannot enforce a foreign key into `catalog.db`. The clock decision forbids a system-clock default. The nutrition insert writes fatty acids, macros, vitamins, and minerals. It does not write other compounds.

## Other ways

- Let `CustomFood.id` autoincrement from 1. Catalog ids already occupy 1 through 100000 in another file, so a logical `foodId` of 50 would name both a catalog food and a user food.
- Insert custom foods into `catalog.db`. Replacing that file would delete the user's foods, and the catalog decision says the file is read-only.
- Store only `foodId`, `quantity`, and `servingId` on `CustomMealFood`, and join the catalog when the meal is shown. A catalog edit would change the macros of a meal the user already saved.

## Stood on

- `docs/PLAN.md` migration queue step 7.
- `docs/tasks/026-custom-food-and-meals.md`. The first custom id is 100001, and a generator that returns 50 fails the insert.
- `docs/parity.md`. Custom food insert, a serving, nutrient rows, and custom meal create, list, detail, and delete are this task.
- `docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md`. User migration `4.sqm` makes `Schema.version` 5. The next file is `5.sqm`.
- `docs/decisions/2026-11-27-offline-catalog-and-logs.md`. `foodId` is a logical id. The meal row keeps the macro snapshot.
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`.
- `docs/decisions/2026-11-30-locale-tag-and-long-ids.md`. The id generator returns a `Long`. The first value is 100001.
- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`. A meal food stores the task 010 macros at log time.
- `docs/decisions/2026-11-30-water-log-date-is-utc.md`. A log date is the injected clock's UTC day.
- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`.
- `docs/decisions/2026-11-27-constructor-injection.md`.
- CalorieCounter `InsertFoodUseCase`, `InsertFoodMeasurementUseCase`, `InsertNutritionDetailsUseCase`, `InsertCustomMealUseCase`, `GetCustomMealsUseCase`, `GetCustomMealDetailUseCase`, and `DeleteCustomMealUseCase`.
- `MealLog.sq` and `MealLogSnapshotTest`.

## Supersedes

None.
