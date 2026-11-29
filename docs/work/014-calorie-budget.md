# 014 Calorie budget

Task 011. The work log number is 014 because `docs/work/011-nutrition-math.md` already exists.

`calorieBudget` returns the int `CreatingPlanFinalFragment` assigns to `calorieBudget` immediately before `insertValueInDB`. The fixtures are in `commonTest`. `commonMain` does not import `java.util`, `android`, `androidx`, or a platform SDK.

No decision file. The task says the test names the legacy function, and `docs/decisions/2026-11-27-test-strategy.md` already puts that rule in `commonTest`.

## Committed

- `2f5a96e627dd55172a96fb1a0290102b0fc8c32d` Mark task 011 in progress. Regenerated `docs/BOARD.md`.
- `5540395bed0a0545172321697653a9a4b1de3491` Add the failing fixtures. No production function in that commit.
- `0d220890a082a69fc3652ad084b2c3f1582939f7` Return the calorie budget `CreatingPlanFinalFragment` stores.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on the fixture commit. Both `:sharedLogic:compileAndroidHostTest` and `:sharedLogic:compileTestKotlinIosSimulatorArm64` failed. The new tests were unresolved references (`calorieBudget`, `OnboardingSex`, `OnboardingGoal`). The build reported 2 failures and finished in 4s.

The same command was green after the implementation. The build finished in 10s. `CalorieBudgetTest` passed 5 tests on Android host and on `iosSimulatorArm64`. No failures. The architecture fitness test passed with the new `commonMain` source.

## Local choices

### The stored number is `CreatingPlanFinalFragment`, times 1.55

Why. Intro position 4 opens `CreatingPlanProgressFragment`, which writes a budget, then `CreatingPlanFinalFragment.onViewCreated` calls `init` and then `insertValueInDB`. `init` writes `calorieBudget` again, and the insert persists that write. Lose calls `weeklyWeightLoss`. Gain calls `weeklyWeightGain`. Maintain calls `maintainWeightView`. All three multiply Mifflin-St Jeor by 1.55. Nothing in the Kotlin sources navigates to `reviewsFragment`. `OnBoardingHostFragment2` goes to starter animation instead, so `ReviewsFragment.maintainWeightView` and its `AverageDay` multipliers are not the stored number. `MakeNewCalorieBudgetUseCase` is not called on this path.

Other ways. Lock `ReviewsFragment` and the multipliers 1.2, 1.374, 1.55, 1.725, and 1.9. That write is not on the finish path. Copy `MakeNewCalorieBudgetUseCase`. The task says not to, and that class multiplies by 1.9 for every goal string.

### A missing gender is the female branch, and the test does not expect 1000

Why. `CreatingPlanFinalFragment` uses `forMaleBMR` only when gender equals `MALE`. Every other value, including a missing gender, uses `forFemaleBMR`. The use case's 1000 is a different function and this path does not call it. `OnboardingSex.Female` is that else branch. The fixtures do not assert 1000.

Other ways. Assert 1000 for a null gender. The finish path does not emit it. Take a nullable sex inside `calorieBudget` and map null to female there. The fragment already chooses the branch before the formula.

### `weeks` is the `Int` already passed into the loss and gain writes

Why. `weeklyWeightLoss` and `weeklyWeightGain` take `weeks`. The `?: 1` that replaces a missing target date sits in `init`, outside those functions. `weeksUntil` reads `LocalDate.now()` and the platform zone. `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md` says shared code does not read the clock. This task does not add kotlinx-datetime.

Other ways. Take a target date and compute the weeks here. That picks a zone and reads the clock. Leave lose and gain out and only return the maintain number. Lose and gain are what the finish path stores for those goals.

### Formatting follows `String.format(Locale.US)` via `Double.toString`

Why. The legacy writes format the BMR product to one decimal and the weekly change to two decimals, then parse that text. `String.format(Locale.US)` rounds the shortest decimal from `Double.toString`. `2.675` formats as `2.68`. `Double.roundTo` scales the exact binary value and formats `2.675` as `2.67`. `java.util` is not a shared iOS API. `lbsToKg` is not the division in `forMaleBMR`: that line divides the `Double` by `2.20462`. The `Int` overload of `lbsToKg` also rounds.

Other ways. Call `Double.roundTo`. The one-decimal text would not match `String.format` on a tie such as `2.675`. Call `lbsToKg`. A whole-pound weight would be rounded before the BMR term.

### A missing weight on lose or gain uses 154 lb

Why. `forMaleBMR` and `forFemaleBMR` default a missing weight to 154 lb, a missing height to 175 cm, and a missing age to 25. The loss and gain differences read `weightLog!!.weight`, so a missing log crashes before a budget is stored. The files show no other weight for that crash. This function uses 154 for that read too. The lose and gain fixtures pass a weight.

Other ways. Throw when lose or gain is missing a weight. That is an error the fragment does not return. Leave the crash path with no result in this function.
