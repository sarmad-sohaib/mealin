# Plan pages stay on the onboarding store

## Decision

After the Part 3 title holds for 3.2 seconds, the profile path asks activity, meals per day, and meal quality, then shows predicted weight. The title wait matches Part 1 and Part 2. The screen then sends `ShowDiet`. That intent moves a `Body` store from `PartThree` to `ActivityLevel`. Any other step, and the pager opening, ignore it.

`ActivityLevel`, `Meals`, `MealQuality`, `PredictedWeight`, `PartFour`, `PlanProgress`, and `PlanResult` are not in the pager list. `OnboardingScreen` draws nothing for them. `ShowDiet`, `ShowPlan`, `AdvancePlan`, `SetMealStop`, `SetDietQuality`, and `OpenToday` do nothing on the pager opening.

Activity has four stops. The default, set when `ShowDiet` finds the unread level `low`, is `MODERATE_ACTIVE`. The stops are `MOSTLY_SEATED`, `LIGHTLY_ACTIVE`, `MODERATE_ACTIVE`, and `MOSTLY_WALKING`. The screen shows the title and the sentence for `activityLevel`. It sends `SetActivity`. Water keeps the factors already in the store: 1.0, 1.1, 1.2, and 1.3. The calorie budget's 1.55 factor does not change with the stop.

Meals per day starts at stop 2, which is 3 meals. The stops are 1 through 4. `mealCount` is the stop plus one. `SetMealStop` clamps to that range and is ignored off the meals page. The count is not a database column. The shipping date function takes the meal count and does not use it. Changing the stop does not change the date.

Meal quality starts at `BALANCED_ISH`, stop 3. The codes are `HIGHLY_PROCESSED`, `MOSTLY_UNHEALTHY`, `BALANCED_ISH`, `CLEAN_EATING`, and `OPTIMIZE`. `SetDietQuality` stores one of those codes and is ignored off the quality page. The quality is not a database column.

Predicted weight is skipped when the goal is `MaintainWeight`. Otherwise Next from meal quality runs the shipping adjustment. The original day count is the same count the achievable page already uses: the pound gap divided by `pacePerWeekLb`, times 7, rounded. The diet multipliers are 1.1, 1.07, 1.05, 1.03, and 1.02. The activity multipliers are 1.1, 1.07, 1.04, and 1.02. An unknown code uses 1.02. The product is clamped from 1.0 through 1.15. The adjusted day count is the original count divided by that product, truncated toward zero. `daysEarly` is the original count minus the adjusted count. The reach month and day are the UTC clock plus the adjusted count. `durationWeeks` is the adjusted count divided by 7, and at least 1. `calorieBudget` is the existing function with that week count. A pace of 0, or a day count of 0, leaves the date alone.

Back moves one page: predicted weight to meal quality, meal quality to meals, meals to activity, and activity to the achievable page. Maintain goes from activity back to the main goal. The part titles, the plan progress, and the plan result have no back.

Next from the last diet page opens the Part 4 title. Maintain labels that title PART 3. Every other goal labels it PART 4. The title is GET YOUR PLAN. The screen chooses the label from `goal`. After 3.2 seconds it sends `ShowPlan`. Maintain, on that intent, sets the reach date 28 days out, `durationWeeks` to 4, and `calorieBudget` to the maintain result of the existing function. The water target is the existing function of the stored pounds and the chosen activity.

Plan progress has three beats. The screen waits 2 seconds, including when motion is reduced, then sends `AdvancePlan`. Beat 1 shows 500K+ and User's Choice. Beat 2 shows 24/7, AI Nutritionist, and Personalized Support. Beat 3 shows 4.5+ and Highly Rated. The third `AdvancePlan` moves to `PlanResult`.

Entering `PlanResult` calls `insertProfile` once, before the button. `saved` becomes true. The profile row stores gender, age, height, and the activity level. The preference row stores the units, the water target, the calorie budget, and the target weight. The target weight is `resolvedGoalTarget`, in pounds. The water unit is `ml` when the profile path has not set one. The kilograms for water are the stored pounds divided by 2.20462. The same call writes a `WeightGoal` and a `WeightLog` when the saved profile carries a current weight. The goal row stores the goal name, the target weight, the activity level, the calorie budget, and the target date. The date and the log date are `formatDateToInt` of the UTC day. The log stores the current pounds. Pace, meals, and diet quality are not written. The pager's `Finish` still writes only the profile and the preference.

The result shows the reach chart, the goal name, `calorieBudget`, `durationWeeks`, and `waterTargetMillilitres`. Maintain says the shape gets better. The button sends `OpenToday`. `StartScreen` then sends `StartIntent.OpenSaved`. That intent reads `profile().calorieBudget` and opens Today. It does not take a number from the screen. A later launch with a profile already opens Today on that stored budget. No paywall, review list, ad, or notification screen is built.

Copy lives in `androidApp/src/main/res/values/strings_onboarding.xml` and in the plan keys of `iosApp/iosApp/Localizable.strings`. The store and `OnboardingStoreTest` live in `sharedLogic`. `fedOnboardingState` copies the new fields from the current state.

## Why

The activity, the date adjustment, the budget, and the saved profile are one rule. The apps already own the sentences and the widgets. The pager store is the store the profile path already uses, so a second plan store would keep the same answers twice.

## Other ways

- Leave the Part 3 title on screen and build the plan in the five-tab task. The product plan names this task as the activity pages and the plan result.
- Recompute the budget, the water target, or the date in Compose and SwiftUI. The screens would each own a copy of the shipping formula.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md`. The Part 3 title still holds for 3.2 seconds. This decision is what opens after that hold.
- `docs/decisions/2026-12-07-first-launch-is-a-start-store.md`. A saved profile opens Today. `OpenSaved` reads the budget that profile already stores.
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`
- `docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md`. The plan insert uses the weight tables that migration already created.
- `docs/calosync-onboarding.md`. The four diet pages, maintain skipping predicted weight, the part label, the three beats, and the write on the plan result before the button.
- `docs/product-plan.md` step 037.

## Supersedes

None.
