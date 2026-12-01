# 025 Onboarding store

Task 017. The work log is `docs/work/025-onboarding-store.md`.

The onboarding store walks the steps and persists a profile. Water target and target weight follow the formulas in the task Outcome. The calorie budget is `calorieBudget` from task 011. The water goal is the value `WaterStore` already reads.

## Committed

- `ae77e91` Mark task 017 in progress. Regenerated `docs/BOARD.md`.

## Checks

`./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test` failed on the fixture commit, before the store and the migration existed. `:sharedLogic:compileAndroidHostTest` failed. The compiler reported unresolved `OnboardingStore`, `OnboardingIntent`, `OnboardingStep`, `OnboardingRepository`, `SavedProfile`, and `SqlDelightOnboardingRepository` in `OnboardingStoreTest.kt`. It also reported that `SqlDelightWaterRepository` has no `userDatabase` parameter. `iosSimulatorArm64Test` did not run because that compile failed first. BUILD FAILED in 8s.
