# Home day reads through ports

## Decision

`HomeDayStore` takes `DayMeals`, `DayBudget`, `DayBurn`, and `WaterRepository` in its constructor. It does not import `SqlDelightMealLogRepository`, `SqlDelightWaterRepository`, or a user-database type.

`DayMeals.forDate` returns eaten calories and the breakfast, lunch, dinner, and snack totals for one `ddMMyyyy` date. Those calorie counts are `Int`. `DayBudget.calorieBudget` returns the stored budget for that date. `DayBudget.weightGoal` returns the current `OnboardingGoal`, or null when none is stored. `DayBurn.calories` returns burned calories for that date. `ZeroDayBurn.calories` returns 0. The store calls that function. The remaining expression does not add the result and does not write 0 in its place.

Remaining is `calorieBudget - eaten`. The state stores that number when it is positive, and 0 otherwise. Water is `WaterRepository.consumedMillilitres` for the same date. The first date is `formatDateToInt` of the injected clock's UTC day. `HomeDayIntent.ShowDay` selects another date.

Macro gram budgets use `HomeViewModel.calculateNutrients` on that budget and goal. Protein share is 0.35 lose, 0.2 maintain, and 0.3 otherwise, divided by 4. Carb share is 0.35 lose, 0.5 maintain, and 0.4 otherwise, divided by 4. Fat share is 0.3, divided by 9. Each result is `roundToInt`.

## Why

`MealLogRepository` can log one food and read that row. It cannot total a day. `MealLog.sq` and the foodlog package belong to task 020. `UserPreference` stores one calorie budget and no weight goal. `WeightGoal` is task 024. Activity rows are task 025. The home store still has to show one day's eaten, burned, remaining, meal totals, and water. Tests pass fakes. `ZeroDayBurn` is the temporary adapter task 025 replaces at the production call site. The floor stays in the store so the apps do not subtract. Health Connect is not a term.

Eaten matches `DashboardData.caloriesConsumed`, which is an `Int`. The four meal totals use the same `Int`. The fixtures are whole calories. Water is already an `Int` on `WaterRepository`.

## Other ways

- Add a day query to `MealLogRepository` and a `SELECT` in `MealLog.sq`. Those files are task 020's. The goal would still be missing, because `WeightGoal` is task 024.
- Read `UserDatabase` inside `HomeDayStore`. The store would import the database implementation, and the review rejects that import.
- Write 0 in the remaining expression and skip `DayBurn`. Task 025 would have no port to replace, and a test could not pass a burned total that stays out of remaining.

## Stood on

- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-constructor-injection.md`
- `docs/decisions/2026-11-27-no-store-and-health-services.md`
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`
- `docs/decisions/2026-11-30-water-log-date-is-utc.md`
- `docs/decisions/2026-12-02-food-search-and-meal-rows.md` stores a meal on the clock's UTC day.
- Task 023 and task 025. Task 025 names `DayBurn` and `ZeroDayBurn`.
- `DashboardData.caloriesLeft` and `HomeFragment.setCaloriesLeft`.
- `HomeViewModel.calculateNutrients`.
- `WaterRepository.consumedMillilitres`.

## Supersedes

None.
