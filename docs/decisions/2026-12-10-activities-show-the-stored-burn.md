# Activities show the stored burn

## Decision

The Activities tab shows today. `ActivityStore` takes `ActivityLogRepository` and a `Clock`. It does not import a SQLDelight implementation. `ActivityState.burned` is `ActivityDayBurn.calories` for the clock's UTC day. `logged` is the name and the duration from `dailySummary` for that day. The screen prints those values. It does not call `activityCalories`.

The list is `activities()`. Opening one loads `levels` for that id. The selected level starts at the row whose name is `medium`, ignoring case, or the first row when that name is absent. `ActivityIntent.SelectLevel` stores a level id that is on that list. `ActivityIntent.Log` writes `activityId`, `activityLevelId`, the minutes, and the clock time through `insert`, then clears the selection and reads the day again. A missing activity, a missing level, and a duration below 1 do nothing. `ActivityIntent.CloseActivity` clears the selection and does not write.

`HomePlaces` shows this screen on Activities. The page title stays Activities, so the five-place journey still reads that title. `StartRoute` and both `StartScreen` files pass the screen in. Those files are outside this task's Owns. Copy lives in `androidApp/src/main/res/values/strings_activity.xml` and in the activity keys of `iosApp/iosApp/Localizable.strings`. The store and `ActivityStoreTest` live in `sharedLogic`.

Health Connect and HealthKit stay out. The screen does not open them.

## Why

The Activities tab is where CaloSync shows today and opens the activity list. Today already reads the burn through `ActivityDayBurn`. A second formula on the screen would be a different number from the one Today shows after a restart.

## Other ways

- Multiply MET by weight on the screen. Today would still use `ActivityDayBurn`, and the two numbers could diverge.
- Leave Activities as the place title. The person could not log, and Today would stay at 0.

## Stood on

- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/decisions/2026-12-05-activity-log-rows-are-user-database-version-5.md`
- `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-11-27-no-store-and-health-services.md`
- `docs/product-plan.md` step 044
- CaloSync `ActivityTodayFragment` opens the activity list, and the list logs one level and one duration. The paywall after a log stays out.

## Supersedes

None.
