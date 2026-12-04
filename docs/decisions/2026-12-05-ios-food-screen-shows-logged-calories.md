# The iOS food screen shows the hit name and the logged calories

## Decision

The iOS food screen renders `FoodLogState`. Each search row shows that hit's `name`. The calorie line shows `logged.calories` from that same state. The screen does not call `getCalculatedCalories`.

The fixture state is one `FoodLogState`. Its hit is named Banana. Its logged food uses food id 2, serving id 3, quantity 1, and calories 89. Protein, fat, and carbohydrates on that object are the catalog numbers for food id 2. The meal id and food-log id are 0 because this fixture is not a database row, and the screen does not show them. While `-FoodFixture` is set, the view keeps this object on screen and still sends intents to `FoodLogStore.apply`.

The search control sends `FoodLogIntent.Search` with the typed query, offset 0, and limit 10. The log control sends `FoodLogIntent.LogMeal` with meal type Breakfast, the food id on the shown hit, and the serving id and quantity already on `logged`.

## Why

`FoodSearchHit` has `id` and `name`. `Search.sq` returns those two columns. A logged meal's calories live on `LoggedFood`. The screen would be a second nutrition implementation if it multiplied catalog calories. `FoodLogStore` starts empty, so the fixture state is built the same way the onboarding screen feeds a budget the store does not start with. The test reads Banana and 89 kcal from the screen and does not compute them. Offset 0 and limit 10 are the arguments `SearchRankingTest` passes. Food id 2's first measurement in `docs/PLAN.md` is id 3, unit Each, quantity 1. `MealLogSnapshotTest` logs meal type Breakfast. The catalog calories for that food are 89.

## Other ways

- Call `getCalculatedCalories` in Swift for the row. Calorie math in `iosApp` fails the review, and the test would be asserting that calculation.
- Add calories to `FoodSearchHit`. That edits `sharedLogic` and `Search.sq`, which this task does not own.
- Ask the search for 1000 rows, the limit in the real-catalog check. That check exists to include food id 2. It is not the page the store test uses.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-28-skie-collects-the-store.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-test-strategy.md`
- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`
- `docs/examples/ios-log-water.md`
- `docs/PLAN.md` for food id 2, 89 kcal, and measurement id 3
- `sharedLogic/src/commonMain/sqldelight/catalog/com/sarmad/mealin/db/Search.sq`
- `SearchRankingTest` and `MealLogSnapshotTest`

## Supersedes

None.
