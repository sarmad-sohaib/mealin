package com.sarmad.mealin.budget

// Business rules: docs/decisions/2026-11-27-test-strategy.md
//
// The number stored at the end of onboarding is CreatingPlanFinalFragment's
// calorieBudget. Intro position 4 opens CreatingPlanProgressFragment, which
// writes a budget, then CreatingPlanFinalFragment.init writes it again and
// insertValueInDB persists that write. ReviewsFragment.maintainWeightView is
// not on this path: nothing navigates to reviewsFragment, so its AverageDay
// multipliers are not the stored number. MakeNewCalorieBudgetUseCase is not
// called. A gender other than MALE, including a missing gender, uses
// forFemaleBMR. That path does not emit 1000.

import kotlin.test.Test
import kotlin.test.assertEquals

class CalorieBudgetTest {

    @Test
    fun creatingPlanFinalMaintainWeightViewMatchesThisMale() {
        assertEquals(
            2785,
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 180,
                heightCm = 180,
                ageYears = 30,
                goal = OnboardingGoal.MaintainWeight,
                targetWeightLb = 160,
                weeks = 12,
            ),
        )
    }

    @Test
    fun creatingPlanFinalMaintainWeightViewMatchesThisFemale() {
        assertEquals(
            2116,
            calorieBudget(
                sex = OnboardingSex.Female,
                weightLb = 140,
                heightCm = 165,
                ageYears = 28,
                goal = OnboardingGoal.MaintainWeight,
                targetWeightLb = 155,
                weeks = 8,
            ),
        )
    }

    @Test
    fun creatingPlanFinalMaintainWeightViewDefaultsAMissingWeightToOneHundredFiftyFourPounds() {
        val withDefaultWeight = calorieBudget(
            sex = OnboardingSex.Male,
            weightLb = null,
            heightCm = 175,
            ageYears = 25,
            goal = OnboardingGoal.MaintainWeight,
            targetWeightLb = 140,
            weeks = 4,
        )
        val withExplicitDefaults = calorieBudget(
            sex = OnboardingSex.Male,
            weightLb = 154,
            heightCm = 175,
            ageYears = 25,
            goal = OnboardingGoal.MaintainWeight,
            targetWeightLb = 140,
            weeks = 4,
        )

        assertEquals(2592, withDefaultWeight)
        assertEquals(2592, withExplicitDefaults)
        assertEquals(
            2592,
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 154,
                heightCm = null,
                ageYears = 25,
                goal = OnboardingGoal.MaintainWeight,
                targetWeightLb = 140,
                weeks = 4,
            ),
        )
        assertEquals(
            2592,
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 154,
                heightCm = 175,
                ageYears = null,
                goal = OnboardingGoal.MaintainWeight,
                targetWeightLb = 140,
                weeks = 4,
            ),
        )
    }

    @Test
    fun creatingPlanFinalWeeklyWeightLossTruncatesAfterTheFormattedDeficit() {
        assertEquals(
            1949,
            calorieBudget(
                sex = OnboardingSex.Male,
                weightLb = 180,
                heightCm = 180,
                ageYears = 30,
                goal = OnboardingGoal.LooseWeight,
                targetWeightLb = 160,
                weeks = 12,
            ),
        )
    }

    @Test
    fun creatingPlanFinalWeeklyWeightGainTruncatesAfterTheFloatSurplus() {
        assertEquals(
            3056,
            calorieBudget(
                sex = OnboardingSex.Female,
                weightLb = 140,
                heightCm = 165,
                ageYears = 28,
                goal = OnboardingGoal.GainWeight,
                targetWeightLb = 155,
                weeks = 8,
            ),
        )
    }
}
