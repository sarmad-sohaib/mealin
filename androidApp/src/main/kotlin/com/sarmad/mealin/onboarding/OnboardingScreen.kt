package com.sarmad.mealin.onboarding

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

@Composable
private fun StepButton(
    label: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = label)
    }
}

@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = state.step.name)
        if (state.step == OnboardingStep.Finished) {
            Text(
                text = stringResource(R.string.onboarding_budget, state.calorieBudget),
            )
        }
        when (state.step) {
            OnboardingStep.Gender -> StepButton("MALE") {
                onIntent(OnboardingIntent.SetGender(gender = "MALE"))
            }
            OnboardingStep.Age -> StepButton("30") {
                onIntent(OnboardingIntent.SetAge(ageYears = 30))
            }
            OnboardingStep.Height -> StepButton("180") {
                onIntent(OnboardingIntent.SetHeight(heightCm = 180))
            }
            OnboardingStep.Weight -> StepButton("70 kg") {
                onIntent(OnboardingIntent.SetWeightLb(weightLb = 180))
                onIntent(OnboardingIntent.SetWeightKg(weightKg = 70f))
            }
            OnboardingStep.Goal -> StepButton("LooseWeight") {
                onIntent(OnboardingIntent.SetGoal(goal = "LooseWeight"))
            }
            OnboardingStep.Activity -> StepButton("MOSTLY_SEATED") {
                onIntent(OnboardingIntent.SetActivity(activityLevel = "MOSTLY_SEATED"))
            }
            OnboardingStep.Units -> StepButton("lb ml cm") {
                onIntent(
                    OnboardingIntent.SetUnits(
                        weightUnit = "lb",
                        waterUnit = "ml",
                        heightUnit = "cm",
                    ),
                )
            }
            OnboardingStep.Weeks -> StepButton("12") {
                onIntent(OnboardingIntent.SetWeeks(weeks = 12))
            }
            OnboardingStep.Body,
            OnboardingStep.PartTwo,
            OnboardingStep.MainGoal,
            OnboardingStep.TargetWeight,
            OnboardingStep.Pace,
            OnboardingStep.Achievable,
            OnboardingStep.PartThree,
            OnboardingStep.ActivityLevel,
            OnboardingStep.Meals,
            OnboardingStep.MealQuality,
            OnboardingStep.PredictedWeight,
            OnboardingStep.PartFour,
            OnboardingStep.PlanProgress,
            OnboardingStep.PlanResult,
            OnboardingStep.Finished,
            -> Unit
        }
        Button(
            onClick = {
                if (state.step == OnboardingStep.Weeks) {
                    onIntent(OnboardingIntent.Finish)
                } else {
                    onIntent(OnboardingIntent.Next)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.onboarding_next))
        }
    }
}
