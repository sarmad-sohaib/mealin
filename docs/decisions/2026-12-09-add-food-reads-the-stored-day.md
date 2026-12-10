# Add food reads the stored day

## Decision

`MealLog.sq` gains `caloriesOnDate`. It selects `mealType` and `totalCalories` for one `date`. `SqlDelightDayMeals` implements `DayMeals` from those rows. Breakfast, lunch, dinner, and snack totals are the stored calories for that meal type, summed, then `roundToInt`. The stored type is compared lowercase. `snacks` is the snack bucket. Eaten is the sum of those four integers. The installed Today store uses `SqlDelightDayMeals`.

`Search.sq` gains `firstServing`, the lowest `FoodMeasurement.id` for a food. `FoodSearchRepository.firstServingId` returns it. `FoodLogIntent.ShowFood` looks up that id for a hit already on the search results and publishes `ShownFood` with `id`, `name`, and `servingId`. A search clears `shown`. The Add screen sends `LogMeal` with the chosen meal type, that food id, that serving id, and quantity 1. The calorie line is `logged.calories`.

`CustomFoodRepository.allFoods` lists the custom food rows. `foodShelves` groups those names, and custom meals whose `isScan` is 0, 1, or 2, into My foods, My meals, Scanned, and Described. The Add screen draws those lists. Creating a food, a meal, a scan, or a description stays a later task.

Add is the center place and the Add control on Today. Both phones use the same five shelves and the same four meal types.

## Why

`MealLogRepository` can log one food and read that row. It cannot total a day, and Today was returning zeros. A meal that is still there after a restart has to be read from `MealLog`. `FoodSearchHit` is an id and a name, so the log intent needs the serving id the catalog already stores. The first measurement on food 2 is id 3. Custom meals already store `isScan`. CaloSync shows a saved meal at 0, a scanned meal at 1, and a described meal at 2. My foods are `CustomFood` rows. This adds no table and no migration.

## Other ways

- Sum `MealLog` in the Android and iOS screens. The apps would own calorie math, and the two screens could round one day differently.
- Send serving id 3 for every log. That serving belongs to food 2. A log of another catalog food would fail.
- Draw My foods, My meals, Scanned, and Described as titles and skip the read. A custom food already stored would stay off the shelf that names it.

## Stood on

- `docs/decisions/2026-12-05-home-day-reads-through-ports.md`. `DayMeals` is the port. The store still does not import a SQLDelight implementation.
- `docs/decisions/2026-12-02-food-search-and-meal-rows.md`. A meal stores the snapshot, the lowercase type, and the clock's UTC day. Food 2's first measurement is id 3.
- `docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md`. `CustomMeal.isScan` is already a column.
- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/product-plan.md` step 040
- CalorieCounter `AddLogFragment` filters `isScan` 1 and 2
- `docs/tasks/040-add-food.md`

## Supersedes

None.
