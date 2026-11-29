# 012 Activity calories

Task 012. The work log is `docs/work/015-activity-calories.md` because the assignment names that file. `docs/work/012-lets-go-chunk.md` already exists.

`activityCalories` returns `mets * (weightLb * 0.45359237) * (durationMinutes / 60.0)`. Weight is the latest log on the same UTC day or earlier with weight greater than 0, else the latest weight greater than 0, else 154 lb. The package has no SQL. It does not read `activityLevels`, and it does not change `caloriesLeft`.

## Committed

- `4d74fc8e20b41313a7786a94fb9e04f414e288d1` Mark task 012 in progress. Regenerated `docs/BOARD.md`.
- `a834150e31a64a937dc78d62761a8c76f82f5241` Add the failing fixtures. No production function in that commit.
- `995d1f0e94d57fcb44f5103df66e2cf6360dd5bf` Compute activity calories so those fixtures pass.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on `a834150e31a64a937dc78d62761a8c76f82f5241`. Both `:sharedLogic:compileTestKotlinIosSimulatorArm64` and `:sharedLogic:compileAndroidHostTest` failed. The new tests were unresolved references (`activityCalories` and `ActivityWeightLog`). The build reported 2 failures and finished in 13s.

The same command was green on `995d1f0e94d57fcb44f5103df66e2cf6360dd5bf`. The build finished in 11s. `testAndroidHostTest` ran 42 tests, 0 failures: `ActivityCaloriesTest` 7, `ArchitectureFitnessTest` 5, `CatalogSchemaTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `SharedLogicAndroidHostTest` 1, `SharedLogicCommonTest` 1. `iosSimulatorArm64Test` ran 37 tests, 0 failures: `ActivityCaloriesTest` 7, `CatalogSchemaTest` 3, `BmiMathTest` 6, `DateMathTest` 3, `NutritionMathTest` 5, `RoundingTest` 5, `UnitConversionTest` 6, `SharedLogicIOSTest` 1, `SharedLogicCommonTest` 1. One MET for 60 minutes at 100 lb is `45.359237`.

## Local choices

### The day is the UTC day of the unix seconds in the query

Why. `ActivitiesDao` compares `date(createdAt / 1000, 'unixepoch')`. That modifier is seconds since 1970-01-01 UTC, and the query does not use `localtime`. `createdAt / 1000` is integer division, which truncates toward zero. The day index is those seconds divided by 86400 with floor division, which orders like the `YYYY-MM-DD` text. A later clock time on that UTC day still counts. The inputs stay epoch milliseconds, which is what Room stores for `WeightLog.createdAt`.

Other ways. Add `kotlinx-datetime` and take a `LocalDate`. Task 013 owns that library, and this task does not edit Gradle files. Compare the raw milliseconds. A weight later on the same UTC day would be dropped, and the query keeps it. Use the device time zone. The query does not name that zone.

### The result is the unrounded product

Why. `getTotalCaloriesBurnedForToday` sums `mets * (weight * 0.45359237) * (durationMinutes / 60.0)` and does not round. The task states that product. `getDailyActivitiesSummary` rounds a grouped sum. This task does not own that summary. The 154 fallback is pounds, then multiplied by `0.45359237`. The function does not call `lbsToKg` and does not use `0.453592f` or `2.20462`.

Other ways. Return the rounded integer from the summary query. A single activity would then differ from the total query by the fraction. Call `lbsToKg`. That divides by `2.20462`.

### A weight log is an integer pound value and an epoch millisecond

Why. `WeightLog.weight` is an `Int`. Room stores the `Date` as epoch milliseconds. `ActivityLog.durationMinutes` is an `Int`. `ActivityLevel.mets` is a `Double`. The function takes those values. Task 025 can pass them in when it sums a day.

Other ways. Take a calendar date the caller already formatted. This task would then trust a day it did not derive from `createdAt / 1000`. Take weight as a `Double`. The shipping column is an integer.
