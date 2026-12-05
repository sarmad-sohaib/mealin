# A food row shows the logged calories

## Decision

`FoodScreen` lists `FoodLogState.results`. Each row shows `FoodSearchHit.name`. When `logged` is not null and `logged.foodId` equals that hit's `id`, the row shows `logged.calories` through `strings_food.xml`. The screen does not call `getCalculatedCalories`.

The log control sends `FoodLogIntent.LogMeal` when `logged` is not null. `foodId`, `servingId`, and `quantity` are copied from that logged food. `mealType` is `breakfast`. When `logged` is null, the control does not invent a serving id or a quantity.

## Why

`FoodSearchHit` is an id and a name. `LoggedFood.calories` is the calorie field on `FoodLogState`. The fixture row has to show Banana at 89 kcal from that state. `FoodLogIntent.LogMeal` needs a meal type, a food id, a serving id, and a quantity. The logged food already has the last three. `docs/parity.md` names breakfast first among the day meals. `docs/decisions/2026-12-02-food-search-and-meal-rows.md` stores the meal type lowercase.

## Other ways

- Add calories, a serving id, and a quantity to `FoodSearchHit`, and add a meal type to `FoodLogState`. That edits `sharedLogic`, which this task does not own.
- Call `getCalculatedCalories` in the composable. The screen decision forbids that math, and a search hit does not carry the catalog row.
- Hardcode serving id 3 and quantity 1 from food id 2 for every log tap. A different food does not use that measurement.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/examples/android-log-water.md`
- `docs/parity.md` day meal totals for breakfast, lunch, dinner, and snacks
- `docs/PLAN.md` food id 2 at 89.0 kcal, first measurement id 3, quantity 1

## Supersedes

None.
