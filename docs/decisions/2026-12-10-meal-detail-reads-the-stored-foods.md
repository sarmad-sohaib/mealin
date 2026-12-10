# Meal detail reads the stored foods

## Decision

`MealLog.sq` gains `foodsForMeal`, `updateMealFood`, `sumFoodsOnMeal`, `foodCountOnMeal`, `updateMealTotals`, `deleteMealFood`, and `deleteMeal`. `foodsForMeal` selects the food-log id, the meal id, the food id, the quantity, and the stored calories for one date. The meal type matches the lowercase type, and `snack` also matches `snacks`. `Search.sq` gains `foodName`, the catalog `Food.name` for one id.

`MealDetailRepository` lists those rows, raises the quantity by 1, lowers it by 1 while it stays at least 1, and removes one food. The name is `foodName`. A missing catalog row uses an empty name. Changing the amount scales the stored calories, protein, fat, and carbohydrates by the new quantity divided by the old quantity. It does not read the catalog again. The meal row's totals become the sum of the foods still on that meal. The last food removed deletes the meal row. `MealDetailStore` takes `MealDetailRepository`, `DayMeals`, and a `Clock`. It does not import a SQLDelight implementation. `MealDetailIntent.Show` publishes the lines and the stored meal integer from `DayMeals` for that type. `Increase`, `Decrease`, and `Remove` write, then publish that same read. The quantity line is the whole number when the stored quantity is whole. The calorie line is the food's stored calories. Today opens this detail from the meal row. Back reads the day again. Both phones use the same detail.

## Why

A logged meal is one `MealLog` and one `MealFoodLog`. Today can total the meal, and it cannot list the food, change the amount, or remove it. The food name is not on the meal row. The catalog name is the name the person searched. Scaling the stored snapshot keeps a later catalog edit from changing a meal that was already logged. `DayMeals` is already the integer Today prints, so the detail total and the day stay one read. This adds no table and no migration.

## Other ways

- Run `getCalculatedCalories` again from the catalog at the new quantity. A catalog edit between the log and the change would replace the snapshot the meal row kept.
- Multiply the calorie text in the Android and iOS screens. The apps would own the calorie math, and the two screens could round one edit differently.
- Delete the row and insert a new meal at the new quantity. The food-log id would change, and the original snapshot would be gone.

## Stood on

- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`. The meal stores the snapshot, the lowercase type, and the clock's UTC day.
- `docs/decisions/2026-12-09-add-food-reads-the-stored-day.md`. `DayMeals` sums those stored calories and rounds once.
- `docs/decisions/2026-12-05-home-day-reads-through-ports.md`. The store takes `DayMeals` and does not import the database.
- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/product-plan.md` step 041
- `docs/tasks/041-meal-detail.md`

## Supersedes

None.
