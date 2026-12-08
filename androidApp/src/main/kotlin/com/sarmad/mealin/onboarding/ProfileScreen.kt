package com.sarmad.mealin.onboarding

// Profile: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// Goal: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers and unit codes are already on OnboardingState. This screen does not convert them.

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.start.delayAfterTheScreenIsUp

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)
private const val partTitleMillis = 3_200L

private enum class ProfileSheet {
    Gender,
    Age,
    Height,
    Weight,
}

@Composable
fun ProfileScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    MaterialExpressiveTheme(
        colorScheme = lightColorScheme(
            primary = DeepGreen,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD7F5E8),
            onPrimaryContainer = DeepGreen,
            secondary = BrightGreen,
            onSecondary = Color(0xFF052E16),
            background = Color(0xFFF4FBF7),
            surface = Color.White,
            onSurface = Color(0xFF10211E),
            onSurfaceVariant = Color(0xFF3E534C),
        ),
    ) {
        var showBody by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delayAfterTheScreenIsUp(partTitleMillis)
            showBody = true
        }
        when {
            state.step == OnboardingStep.PartTwo -> {
                LaunchedEffect(state.step) {
                    delayAfterTheScreenIsUp(partTitleMillis)
                    onIntent(OnboardingIntent.ShowGoals)
                }
                PartHeading(
                    label = stringResource(R.string.profile_part),
                    title = stringResource(R.string.profile_part_title),
                    labelTag = "profile-part",
                    titleTag = "profile-part-title",
                    reduceMotion = reduceMotion,
                    modifier = modifier,
                )
            }
            state.step == OnboardingStep.PartThree -> {
                LaunchedEffect(state.step) {
                    delayAfterTheScreenIsUp(partTitleMillis)
                    onIntent(OnboardingIntent.ShowDiet)
                }
                PartHeading(
                    label = stringResource(R.string.goal_part),
                    title = stringResource(R.string.goal_part_title),
                    labelTag = "goal-part",
                    titleTag = "goal-part-title",
                    reduceMotion = reduceMotion,
                    modifier = modifier,
                )
            }
            state.step == OnboardingStep.PartFour -> {
                LaunchedEffect(state.step) {
                    delayAfterTheScreenIsUp(partTitleMillis)
                    onIntent(OnboardingIntent.ShowPlan)
                }
                PartHeading(
                    label = if (state.goal == "MaintainWeight") {
                        stringResource(R.string.goal_part)
                    } else {
                        stringResource(R.string.plan_part)
                    },
                    title = stringResource(R.string.plan_part_title),
                    labelTag = "plan-part",
                    titleTag = "plan-part-title",
                    reduceMotion = reduceMotion,
                    modifier = modifier,
                )
            }
            state.step == OnboardingStep.ActivityLevel ||
                state.step == OnboardingStep.Meals ||
                state.step == OnboardingStep.MealQuality ||
                state.step == OnboardingStep.PredictedWeight ||
                state.step == OnboardingStep.PlanProgress ||
                state.step == OnboardingStep.PlanResult -> PlanScreen(
                state = state,
                onIntent = onIntent,
                reduceMotion = reduceMotion,
                modifier = modifier,
            )
            state.step == OnboardingStep.MainGoal ||
                state.step == OnboardingStep.TargetWeight ||
                state.step == OnboardingStep.Pace ||
                state.step == OnboardingStep.Achievable -> GoalScreen(
                state = state,
                onIntent = onIntent,
                reduceMotion = reduceMotion,
                modifier = modifier,
            )
            !showBody -> PartHeading(
                label = stringResource(R.string.start_part),
                title = stringResource(R.string.start_part_title),
                labelTag = null,
                titleTag = null,
                reduceMotion = reduceMotion,
                modifier = modifier,
            )
            else -> ProfileForm(
                state = state,
                onIntent = onIntent,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun PartHeading(
    label: String,
    title: String,
    labelTag: String?,
    titleTag: String?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    var entered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        entered = true
    }
    val offset by animateDpAsState(
        targetValue = if (entered) 0.dp else 40.dp,
        animationSpec = if (reduceMotion) {
            motion.fastEffectsSpec()
        } else {
            motion.slowSpatialSpec()
        },
        label = "profile-part",
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .offset(y = offset)
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            color = BrightGreen,
            style = MaterialTheme.typography.titleLarge,
            modifier = if (labelTag == null) Modifier else Modifier.testTag(labelTag),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = if (titleTag == null) {
                Modifier.padding(top = 8.dp)
            } else {
                Modifier
                    .padding(top = 8.dp)
                    .testTag(titleTag)
            },
        )
    }
}

@Composable
private fun ProfileForm(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by remember { mutableStateOf<ProfileSheet?>(null) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeContentPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.profile_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProfileCard(
                    label = stringResource(R.string.profile_gender),
                    value = genderLabel(state.gender),
                    tag = "profile-gender",
                    onClick = { sheet = ProfileSheet.Gender },
                )
                ProfileCard(
                    label = stringResource(R.string.profile_age),
                    value = stringResource(R.string.profile_age_value, state.ageYears),
                    tag = "profile-age",
                    onClick = { sheet = ProfileSheet.Age },
                )
                ProfileCard(
                    label = stringResource(R.string.profile_height),
                    value = heightLabel(state),
                    tag = "profile-height",
                    onClick = { sheet = ProfileSheet.Height },
                )
                ProfileCard(
                    label = stringResource(R.string.profile_weight),
                    value = weightLabel(state),
                    tag = "profile-weight",
                    onClick = { sheet = ProfileSheet.Weight },
                )
            }
            Button(
                onClick = { onIntent(OnboardingIntent.Next) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.onboarding_next))
            }
        }
        val openSheet = sheet
        if (openSheet != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable { sheet = null },
            )
            ProfilePicker(
                state = state,
                sheet = openSheet,
                onIntent = onIntent,
                onClose = { sheet = null },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun ProfileCard(
    label: String,
    value: String,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "✎",
                color = BrightGreen,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
                .clickable(onClick = onClick),
        )
    }
}

@Composable
private fun ProfilePicker(
    state: OnboardingState,
    sheet: ProfileSheet,
    onIntent: (OnboardingIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Color.White)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = sheetTitle(sheet),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("profile-sheet-title"),
        )
        Text(
            text = sheetValue(state = state, sheet = sheet),
            style = MaterialTheme.typography.displaySmall,
            color = DeepGreen,
        )
        when (sheet) {
            ProfileSheet.Gender -> {
                PickerButton(
                    label = stringResource(R.string.profile_male),
                    tag = "profile-pick-male",
                    onClick = {
                        onIntent(OnboardingIntent.SetGender(gender = "MALE"))
                        onClose()
                    },
                )
                PickerButton(
                    label = stringResource(R.string.profile_female),
                    tag = "profile-pick-female",
                    onClick = {
                        onIntent(OnboardingIntent.SetGender(gender = "FEMALE"))
                        onClose()
                    },
                )
            }
            ProfileSheet.Age -> Stepper(
                minusTag = "profile-age-minus",
                plusTag = "profile-age-plus",
                onMinus = { onIntent(OnboardingIntent.SetAge(ageYears = state.ageYears - 1)) },
                onPlus = { onIntent(OnboardingIntent.SetAge(ageYears = state.ageYears + 1)) },
            )
            ProfileSheet.Height -> {
                UnitRow(
                    leftLabel = stringResource(R.string.profile_unit_cm),
                    leftTag = "profile-unit-cm",
                    leftSelected = state.heightUnit != "ft",
                    rightLabel = stringResource(R.string.profile_unit_ft),
                    rightTag = "profile-unit-ft",
                    rightSelected = state.heightUnit == "ft",
                    onLeft = {
                        onIntent(
                            OnboardingIntent.SetUnits(
                                weightUnit = state.weightUnit.ifEmpty { "lb" },
                                waterUnit = "ml",
                                heightUnit = "cm",
                            ),
                        )
                    },
                    onRight = {
                        onIntent(
                            OnboardingIntent.SetUnits(
                                weightUnit = state.weightUnit.ifEmpty { "lb" },
                                waterUnit = "ml",
                                heightUnit = "ft",
                            ),
                        )
                    },
                )
                Stepper(
                    minusTag = "profile-height-minus",
                    plusTag = "profile-height-plus",
                    onMinus = {
                        onIntent(
                            OnboardingIntent.SetHeight(
                                heightCm = steppedProfileHeight(
                                    currentCm = state.heightCm,
                                    heightUnit = state.heightUnit,
                                    delta = -1,
                                ),
                            ),
                        )
                    },
                    onPlus = {
                        onIntent(
                            OnboardingIntent.SetHeight(
                                heightCm = steppedProfileHeight(
                                    currentCm = state.heightCm,
                                    heightUnit = state.heightUnit,
                                    delta = 1,
                                ),
                            ),
                        )
                    },
                )
            }
            ProfileSheet.Weight -> {
                UnitRow(
                    leftLabel = stringResource(R.string.profile_unit_lb),
                    leftTag = "profile-unit-lb",
                    leftSelected = state.weightUnit != "kg",
                    rightLabel = stringResource(R.string.profile_unit_kg),
                    rightTag = "profile-unit-kg",
                    rightSelected = state.weightUnit == "kg",
                    onLeft = {
                        onIntent(
                            OnboardingIntent.SetUnits(
                                weightUnit = "lb",
                                waterUnit = "ml",
                                heightUnit = state.heightUnit.ifEmpty { "cm" },
                            ),
                        )
                    },
                    onRight = {
                        onIntent(
                            OnboardingIntent.SetUnits(
                                weightUnit = "kg",
                                waterUnit = "ml",
                                heightUnit = state.heightUnit.ifEmpty { "cm" },
                            ),
                        )
                    },
                )
                Stepper(
                    minusTag = "profile-weight-minus",
                    plusTag = "profile-weight-plus",
                    onMinus = { changeWeight(state = state, delta = -1, onIntent = onIntent) },
                    onPlus = { changeWeight(state = state, delta = 1, onIntent = onIntent) },
                )
            }
        }
        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile-picker-done"),
        ) {
            Text(text = stringResource(R.string.profile_done))
        }
    }
}

@Composable
private fun PickerButton(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Text(text = label)
    }
}

@Composable
private fun Stepper(
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onMinus,
            modifier = Modifier
                .weight(1f)
                .testTag(minusTag),
        ) {
            Text(text = stringResource(R.string.profile_minus))
        }
        Button(
            onClick = onPlus,
            modifier = Modifier
                .weight(1f)
                .testTag(plusTag),
        ) {
            Text(text = stringResource(R.string.profile_plus))
        }
    }
}

@Composable
private fun UnitRow(
    leftLabel: String,
    leftTag: String,
    leftSelected: Boolean,
    rightLabel: String,
    rightTag: String,
    rightSelected: Boolean,
    onLeft: () -> Unit,
    onRight: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        UnitButton(
            label = leftLabel,
            tag = leftTag,
            selected = leftSelected,
            onClick = onLeft,
            modifier = Modifier.weight(1f),
        )
        UnitButton(
            label = rightLabel,
            tag = rightTag,
            selected = rightSelected,
            onClick = onRight,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun UnitButton(
    label: String,
    tag: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.testTag(tag),
        ) {
            Text(text = label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.testTag(tag),
        ) {
            Text(text = label)
        }
    }
}

private fun changeWeight(
    state: OnboardingState,
    delta: Int,
    onIntent: (OnboardingIntent) -> Unit,
) {
    if (state.weightUnit == "kg") {
        onIntent(OnboardingIntent.SetWeightKg(weightKg = (state.displayedWeightKg + delta).toFloat()))
    } else {
        onIntent(OnboardingIntent.SetWeightLb(weightLb = state.weightLb + delta))
    }
}

@Composable
private fun genderLabel(gender: String): String {
    return if (gender == "FEMALE") {
        stringResource(R.string.profile_female)
    } else {
        stringResource(R.string.profile_male)
    }
}

@Composable
private fun heightLabel(state: OnboardingState): String {
    return if (state.heightUnit == "ft") {
        stringResource(R.string.profile_height_ft, state.heightFeet, state.heightInches)
    } else {
        stringResource(R.string.profile_height_cm, state.heightCm)
    }
}

@Composable
private fun weightLabel(state: OnboardingState): String {
    return if (state.weightUnit == "kg") {
        stringResource(R.string.profile_weight_kg, state.displayedWeightKg)
    } else {
        stringResource(R.string.profile_weight_lb, state.weightLb)
    }
}

@Composable
private fun sheetTitle(sheet: ProfileSheet): String {
    return when (sheet) {
        ProfileSheet.Gender -> stringResource(R.string.profile_gender_title)
        ProfileSheet.Age -> stringResource(R.string.profile_age_title)
        ProfileSheet.Height -> stringResource(R.string.profile_height_title)
        ProfileSheet.Weight -> stringResource(R.string.profile_weight_title)
    }
}

@Composable
private fun sheetValue(
    state: OnboardingState,
    sheet: ProfileSheet,
): String {
    return when (sheet) {
        ProfileSheet.Gender -> genderLabel(state.gender)
        ProfileSheet.Age -> stringResource(R.string.profile_age_value, state.ageYears)
        ProfileSheet.Height -> heightLabel(state)
        ProfileSheet.Weight -> weightLabel(state)
    }
}
