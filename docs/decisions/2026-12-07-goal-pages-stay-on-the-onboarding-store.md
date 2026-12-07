# Goal pages stay on the onboarding store

## Decision

After the Part 2 title holds for 3.2 seconds, the profile path asks the main goal, the target weight, how fast, then shows the achievable step. The title wait is the same beat as Part 1: on Android it runs in `delayAfterTheScreenIsUp`, and on iOS it sleeps 3.2 seconds from the moment the title is on screen. Reduced motion still waits. The screen then sends `ShowGoals`. That intent moves a `Body` store from `PartTwo` to `MainGoal`. Any other step, and the pager opening, ignore it.

`MainGoal`, `TargetWeight`, `Pace`, `Achievable`, and `PartThree` are not in the pager list. The pager still walks gender, age, height, weight, goal, activity, units, and weeks. `OnboardingScreen` draws nothing for the new steps. `Back`, `SetTargetDisplay`, and `SetPaceHundredths` do nothing on the pager opening.

The three cards are Lose Weight, Gain Weight, and Get in Shape. They store `LooseWeight`, `GainWeight`, and `MaintainWeight`. Next stays hidden until `goal` is not empty. Each card shows the insight for that goal. The insight uses the entered age, the entered weight, and the entered height. The store publishes `bmiWhole`, `bmiTenth`, `bmiCategory`, and the three message codes `loseInsight`, `gainInsight`, and `shapeInsight`. The category is `underweight` below 18.5, `healthy` below 25, `overweight` below 30, and `obese` from 30. The message code is that category plus `_lose`, `_gain`, or `_shape`. The screen places the age, the two BMI parts, the category word, and the message. It does not divide a weight by a height.

`targetWeightLb` stays the suggested double the pager already publishes. A profile `SetGoal` clears a chosen target and a chosen pace. Maintain sets the goal target to the current pounds. Lose and gain start from that suggestion, then apply the shipping gap: 3 divided by 0.453592 pounds. When the suggestion is that close to the current weight, or closer, lose uses the current weight minus the gap and gain uses the current weight plus the gap. The screen shows `displayedTargetWeight`, which is that integer in the current weight unit. `SetTargetDisplay` stores the tick the ruler sent, clamps it to the ruler, and clears the pace. Pounds stay pounds. Kilograms go through `kgToLbs`. Changing the goal later recomputes the suggestion.

The ruler limits come from `getWeightForBmi` at 13 and at 60, plus 4.4 pounds. Lose stops 4.4 pounds under the current weight. Gain starts 4.4 pounds over it. The current weight is `weightLb` or `displayedWeightKg`, with a double arrow beside the target. The unit switch is `SetUnits` with the height unit already on the state and water unit `ml`.

The pace page stores `pacePerWeekLb` in pounds, to two decimals. The limits follow the shipping weekly-kilogram window: the gap in kilograms, 16 to 120 weeks on the slow side and 4 to 60 weeks on the fast side, then a 1000-calorie floor on the 1.55 maintenance estimate, and a floor of 0.1 kilogram. Turtle is the slow end. Rabbit is the fast end. The screen shows `paceWhole` and `paceFraction`, and the same pair for the two ends. `SetPaceHundredths` clamps to that window and stores the pounds. The first visit uses the center of the window. A later target change starts the pace over.

Next from the pace page sets the week count to the pound gap divided by `pacePerWeekLb`, rounded, and at least 1. `calorieBudget` is that existing function with the goal target and that week count. The achievable page shows `calorieBudget`, `deltaWeight`, and `reachMonth` with `reachDay`. The date is the UTC clock plus the pound gap divided by the pace, times 7, rounded. The screen draws those two weights on the chart. It does not calculate a budget or a date.

Maintain skips target, pace, and the chart. Next from `MainGoal` opens `PartThree`. The title is PART 3 and FITNESS AND DIET. It does not open an activity page. MealIn does not write an activity log here, because the activity pages still follow this title. Nothing on these pages calls `insertProfile`. `saved` stays false.

Back moves one page: achievable to pace, pace to target, target to the main goal, and the main goal to the profile form. The Part 3 title has no back and no Next.

Copy lives in `androidApp/src/main/res/values/strings_onboarding.xml` and in the goal keys of `iosApp/iosApp/Localizable.strings`. The store and `OnboardingStoreTest` live in `sharedLogic`. `fedOnboardingState` copies the new fields from the current state.

## Why

The goal, the target, the pace, and the budget are one rule. The apps already own the sentences and the widgets. The pager store is the store the profile path already uses, so a second goal store would keep the same answers twice.

## Other ways

- Keep the Part 2 title on screen and leave the goal pages for a later task. The product plan names this task as the goal pages, and the title is only the hold before them.
- Copy the CaloSync pager, including the back skip from pace to the main goal and the activity-log write on maintain. MealIn goes back one page, and the activity pages are task 037.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-07-profile-is-one-onboarding-step.md`. The Part 2 title still holds for 3.2 seconds. This decision is what opens after that hold.
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`
- `docs/calosync-onboarding.md`. The four goal pages, maintain skipping three of them, the suggestion, the ruler, the turtle and the rabbit, and the stored budget.
- `docs/product-plan.md` step 036.

## Supersedes

None.
