# 011 Nutrition math

Task 010. The work log number is 011 because `docs/work/001-repo-setup.md` through `docs/work/008-catalog-export.md` already exist, and the other agent writes `docs/work/010-sqldelight-databases.md`.

Pure helpers from CalorieCounter `:common`, reimplemented in `com.sarmad.mealin.nutrition`. Fixtures are in `commonTest`. `commonMain` does not import `java.util`, `android`, `androidx`, or a platform SDK.

Decision: `docs/decisions/2026-11-29-format-date-to-int-takes-calendar-fields.md`. It cites `docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md` and `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`.

## Committed

- `951ef4054f688f194813caf2a4eb974a4c2792f8` Mark task 010 in progress. Regenerated `docs/BOARD.md`.
- `da32c531ce07903983df33ada346446594fb99d6` Record that `formatDateToInt` takes a day, a month, and a year. Regenerated `docs/decisions/INDEX.md`.
- `10540505f76dcf80ccc8c7733fb643fa0e13d874` Add the failing fixtures. No production functions in that commit.
- `352db09a8faf9535762c9d2affc0fa37f1f65b16` Reimplement the helpers so those fixtures pass.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on the fixture commit. Both `:sharedLogic:compileTestKotlinIosSimulatorArm64` and `:sharedLogic:compileAndroidHostTest` failed. The new tests were unresolved references (`calculateBMIFromCmAndLbs`, `getCalculatedCalories`, `formatDateToInt`, `roundTo`, `lbsToKg`, and the other helpers). The build reported 2 failures and finished in 13s.

The same command was green after the implementation. The build finished in 8s. Each new test class passed on Android host and on `iosSimulatorArm64`: `NutritionMathTest` 5, `BmiMathTest` 6, `DateMathTest` 3, `RoundingTest` 5, `UnitConversionTest` 6. No failures. The architecture fitness test passed with the new `commonMain` sources.

## Local choices

### `formatDateToInt` takes a day, a month, and a year

Why. The legacy function prints `ddMMyyyy` from a `java.util.Date`. Those three fields are that text. The decision file records this, including the two alternatives that were not taken.

Other ways. Those alternatives are in the decision file: epoch milliseconds in a chosen time zone, or a `kotlinx-datetime` `LocalDate` added in this task.

### `millisToDate` is not ported

Why. It formats epoch milliseconds with `java.util.Date` in the JVM default time zone. No task, plan, parity note, or named decision states that zone. `docs/parity.md` lists `millisToDate` on this task. The assignment for this session says to leave it out rather than pick a zone.

Other ways. Format milliseconds in the device zone. Format them in UTC. Both invent a zone this task was told not to pick.

### `Double.roundTo` and `Float.roundTo` are different reimplementations

Why. `Double.roundTo` is `BigDecimal(double).setScale(HALF_UP).toFloat()`, including `0f` for NaN and infinity. `Float.roundTo` is `String.format(Locale.US, "%.Nf", float).toFloat()`, which keeps NaN and infinity, and it rejects a negative decimal count. `toFeet`, `convertMlToOz`, `convertOzToMl`, and `feetInchesToCenti` use that same two-decimal format. `java.math.BigDecimal` and `String.format` are not a shared iOS API. The exact-value path is integer digits of the double. The format path rounds the shortest decimal from `Double.toString`, which is what `Formatter` rounds for `%f`.

Other ways. Round both helpers with one scale-and-multiply. `1.005` and the NaN fixtures would not match both legacy functions. Add a decimal library in `gradle/libs.versions.toml`. This task does not edit that file.

### Each pound factor stays in the function that uses it

Why. `calculateBMIFromCmAndLbs` multiplies by `0.453592f`. `lbsToKg`, `kgToLbs`, and `getWeightForBmi` use `2.20462`. Water uses `29.5735` in each water function. `docs/PLAN.md` says task 010 tests each helper with its own constant, and nobody unifies them. For 100 cm and 100 lb the BMI result is `45.3592f` and `lbsToKg` is `45.359295f`.

Other ways. One shared pounds constant for BMI and `lbsToKg`. The two results would become one function. Use `0.45359237` here. That factor is task 012's activity calories.

### `Units.kt` enums are not ported

Why. The Done when list does not require `WeightTargetGoal`, `AverageDay`, `Gender`, `WeightUnit`, `WaterUnit`, or `HeightUnit`. `Status` and `DispatcherProvider` are not ported. `docs/parity.md` names `UnitsTest` for those enums. This session follows the Done when list.

Other ways. Port every enum in `Units.kt` and add `UnitsTest`, because parity names that test. Port only `WeightUnit`, `WaterUnit`, and `HeightUnit`. The Done when list names neither set.
