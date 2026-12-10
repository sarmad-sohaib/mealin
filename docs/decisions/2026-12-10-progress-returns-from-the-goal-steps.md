# Progress returns from the goal steps

## Decision

The Progress tab shows the stored weight. `WeightState.currentWeightLb` is `currentWeightLb()` or 0 when no log exists. The screen prints that integer, the goal name, and `targetWeightLb`. It does not convert a unit. Logging sends `WeightIntent.WeighIn` with the pounds the person typed, a null goal id, and `updateCurrent` false. A blank field and a value below 1 are ignored.

Weight settings is a page on that tab. It shows the same three stored values. Change goal opens the existing goal pages on an `OnboardingStore` constructed with `returnAfterGoal`. That store reads `profile()` for gender, age, height, and the units. A stored age or height of 0 uses the profile defaults, 26 years and 175 or 162 centimetres. `startingWeightLb` is the logged pounds. When that is 0, the store uses 172 or 139. The first step is `MainGoal`. The pages are the same four. Maintain still skips target, pace, and the chart.

Next from maintain, and Next from the achievable page, set `goalReturned` and stay on that step. They do not open Part 3. `storedTargetLb` is the resolved pound target already on the snapshot. `calorieBudget` is the budget already on that snapshot. The screen sends `WeightIntent.SetGoal` with `goal`, `storedTargetLb`, and `calorieBudget`. A blank goal is ignored. A target below 1 is ignored. `WeightLog.sq` gains `replaceGoal`. It inserts one `WeightGoal` from the latest row, with the new goal, target, and budget, and keeps that row's activity level and target date. There is no new table and no migration. `Settings.sq` gains `updateTargetWeight`, which writes `UserPreference.targetWeightLb`. The weight log is left as it was. Back on the main goal of a returning store does nothing. The Progress back control leaves the pages.

Personal info is a page on weight settings. It shows `gender`, `ageYears`, and `heightCm` from `SettingsState`. It does not edit them.

`HomePlaces`, `StartRoute`, and `StartScreen` pass the weight store, the settings store, and the returning goal store into Progress. That is the tab a guest and a saved profile already reach. The page title stays Progress, so the five-place journey still reads that title. Copy lives in `androidApp/src/main/res/values/strings_progress.xml` and in the progress keys of `iosApp/iosApp/Localizable.strings`.

## Why

Progress is where CaloSync logs a weight, opens weight settings, walks the goal pages, and opens personal info. The goal pages already live on the onboarding store. A returning visit has to write the goal the person just chose, because a restart has to show it. The first-run path still stops at Part 3 and still writes on the plan result.

## Other ways

- Follow CaloSync's `setGoal` flag through activity, meals, predicted weight, and the plan result. Activity is task 044, and this task names the goal steps.
- Keep the new goal on the screen only. A restart would show the goal that was already stored.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md`
- `docs/decisions/2026-12-05-weight-rows-are-user-database-version-4.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/calosync-onboarding.md`. Changing the goal later opens the same goal pages. The return path is this task.
- `docs/product-plan.md` step 043

## Supersedes

None.
