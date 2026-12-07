package com.sarmad.mealin.onboarding

// Goal: docs/decisions/2026-12-07-goal-pages-stay-on-the-onboarding-store.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers on screen are already on OnboardingState. This screen does not convert them.

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

private val CardShape = RoundedCornerShape(24.dp)

@Composable
fun GoalScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LinearProgressIndicator(
            progress = { goalProgress(state.step) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal-progress"),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
        )
        OutlinedButton(
            onClick = { onIntent(OnboardingIntent.Back) },
            modifier = Modifier.testTag("goal-back"),
        ) {
            Text(text = stringResource(R.string.goal_back))
        }
        AnimatedContent(
            targetState = state.step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(animationSpec = motion.fastEffectsSpec()) togetherWith
                        fadeOut(animationSpec = motion.fastEffectsSpec())
                } else {
                    slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { width -> width / 5 } +
                        fadeIn(animationSpec = motion.defaultEffectsSpec()) togetherWith
                        slideOutHorizontally(animationSpec = motion.defaultSpatialSpec()) { width -> -width / 5 } +
                        fadeOut(animationSpec = motion.defaultEffectsSpec())
                }
            },
            label = "goal-step",
        ) { step ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (step) {
                    OnboardingStep.MainGoal -> GoalCards(
                        state = state,
                        onIntent = onIntent,
                    )
                    OnboardingStep.TargetWeight -> TargetWeightPage(
                        state = state,
                        onIntent = onIntent,
                    )
                    OnboardingStep.Pace -> PacePage(
                        state = state,
                        onIntent = onIntent,
                    )
                    OnboardingStep.Achievable -> AchievablePage(state = state)
                    else -> Unit
                }
            }
        }
        if (state.step != OnboardingStep.MainGoal || state.goal.isNotEmpty()) {
            Button(
                onClick = { onIntent(OnboardingIntent.Next) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal-next"),
            ) {
                Text(text = stringResource(R.string.onboarding_next))
            }
        }
    }
}

@Composable
private fun GoalCards(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    Text(
        text = stringResource(R.string.goal_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("goal-title"),
    )
    GoalCard(
        title = stringResource(R.string.goal_lose),
        insight = insightLine(state = state, code = state.loseInsight),
        goal = "LooseWeight",
        selected = state.goal == "LooseWeight",
        cardTag = "goal-lose",
        insightTag = "goal-lose-insight",
        female = state.gender == "FEMALE",
        onIntent = onIntent,
    )
    GoalCard(
        title = stringResource(R.string.goal_gain),
        insight = insightLine(state = state, code = state.gainInsight),
        goal = "GainWeight",
        selected = state.goal == "GainWeight",
        cardTag = "goal-gain",
        insightTag = "goal-gain-insight",
        female = state.gender == "FEMALE",
        onIntent = onIntent,
    )
    GoalCard(
        title = stringResource(R.string.goal_shape),
        insight = insightLine(state = state, code = state.shapeInsight),
        goal = "MaintainWeight",
        selected = state.goal == "MaintainWeight",
        cardTag = "goal-shape",
        insightTag = "goal-shape-insight",
        female = state.gender == "FEMALE",
        onIntent = onIntent,
    )
}

@Composable
private fun GoalCard(
    title: String,
    insight: String,
    goal: String,
    selected: Boolean,
    cardTag: String,
    insightTag: String,
    female: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val border = if (selected) {
        Modifier.border(
            width = 2.dp,
            color = MaterialTheme.colorScheme.secondary,
            shape = CardShape,
        )
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .then(border)
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onIntent(OnboardingIntent.SetGoal(goal = goal)) }
            .padding(16.dp)
            .testTag(cardTag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GoalFigure(
            female = female,
            selected = selected,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = insight,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(insightTag),
            )
        }
    }
}

@Composable
private fun GoalFigure(
    female: Boolean,
    selected: Boolean,
) {
    val accent = if (selected) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Canvas(modifier = Modifier.size(width = 56.dp, height = 88.dp)) {
        val head = size.minDimension * 0.22f
        drawCircle(
            color = accent,
            radius = head,
            center = Offset(size.width / 2f, head + 4f),
        )
        val body = Path().apply {
            val shoulder = if (female) size.width * 0.62f else size.width * 0.78f
            val hip = if (female) size.width * 0.7f else size.width * 0.5f
            moveTo(size.width / 2f, head * 2f)
            lineTo((size.width + shoulder) / 2f, size.height * 0.48f)
            lineTo((size.width + hip) / 2f, size.height * 0.92f)
            lineTo((size.width - hip) / 2f, size.height * 0.92f)
            lineTo((size.width - shoulder) / 2f, size.height * 0.48f)
            close()
        }
        drawPath(path = body, color = accent.copy(alpha = 0.85f))
    }
}

@Composable
private fun TargetWeightPage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val title = buildAnnotatedString {
        append(stringResource(R.string.goal_target_before))
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)) {
            append(stringResource(R.string.goal_target_word))
        }
        append(stringResource(R.string.goal_target_after))
    }
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("goal-target-title"),
    )
    UnitSwitch(
        kilograms = state.weightUnit == "kg",
        onIntent = onIntent,
        heightUnit = state.heightUnit,
    )
    Text(
        text = state.displayedTargetWeight.toString(),
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("goal-target-value"),
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = "↔")
        Text(
            text = state.weightLb.toString().let { pounds ->
                if (state.weightUnit == "kg") {
                    state.displayedWeightKg.toString()
                } else {
                    pounds
                }
            },
            modifier = Modifier.testTag("goal-current-weight"),
        )
    }
    Ruler(
        state = state,
        onIntent = onIntent,
    )
    Stepper(
        minusTag = "goal-target-minus",
        plusTag = "goal-target-plus",
        onMinus = { onIntent(OnboardingIntent.SetTargetDisplay(amount = state.displayedTargetWeight - 1)) },
        onPlus = { onIntent(OnboardingIntent.SetTargetDisplay(amount = state.displayedTargetWeight + 1)) },
    )
}

@Composable
private fun PacePage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    Text(
        text = stringResource(R.string.goal_pace_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("goal-pace-title"),
    )
    UnitSwitch(
        kilograms = state.weightUnit == "kg",
        onIntent = onIntent,
        heightUnit = state.heightUnit,
    )
    Text(
        text = if (state.goal == "GainWeight") {
            stringResource(R.string.goal_pace_gain)
        } else {
            stringResource(R.string.goal_pace_lose)
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = paceText(whole = state.paceWhole, fraction = state.paceFraction),
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("goal-pace-value"),
    )
    val minimum = state.paceMinWhole * 100 + state.paceMinFraction
    val maximum = state.paceMaxWhole * 100 + state.paceMaxFraction
    val current = state.paceWhole * 100 + state.paceFraction
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.goal_turtle) + " " + paceText(
                whole = state.paceMinWhole,
                fraction = state.paceMinFraction,
            ),
            modifier = Modifier.testTag("goal-turtle"),
        )
        Text(
            text = stringResource(R.string.goal_rabbit) + " " + paceText(
                whole = state.paceMaxWhole,
                fraction = state.paceMaxFraction,
            ),
            modifier = Modifier.testTag("goal-rabbit"),
        )
    }
    val rangeEnd = if (maximum <= minimum) minimum + 1 else maximum
    Slider(
        value = current.coerceIn(minimum, rangeEnd).toFloat(),
        onValueChange = { value ->
            onIntent(OnboardingIntent.SetPaceHundredths(hundredths = value.toInt()))
        },
        valueRange = minimum.toFloat()..rangeEnd.toFloat(),
        modifier = Modifier.testTag("goal-pace-slider"),
    )
    Stepper(
        minusTag = "goal-pace-minus",
        plusTag = "goal-pace-plus",
        onMinus = { onIntent(OnboardingIntent.SetPaceHundredths(hundredths = current - 1)) },
        onPlus = { onIntent(OnboardingIntent.SetPaceHundredths(hundredths = current + 1)) },
    )
}

@Composable
private fun AchievablePage(state: OnboardingState) {
    Text(
        text = stringResource(R.string.goal_achievable),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("goal-achievable"),
    )
    Text(
        text = stringResource(
            if (state.goal == "GainWeight") R.string.goal_gain_by else R.string.goal_lose_by,
            state.deltaWeight,
            stringResource(if (state.weightUnit == "kg") R.string.goal_unit_kg else R.string.goal_unit_lb),
            monthName(state.reachMonth),
            state.reachDay,
        ),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.testTag("goal-reach"),
    )
    WeightChart(
        today = if (state.weightUnit == "kg") state.displayedWeightKg else state.weightLb,
        target = state.displayedTargetWeight,
    )
    Text(
        text = stringResource(R.string.goal_budget, state.calorieBudget),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("goal-budget"),
    )
}

@Composable
private fun WeightChart(
    today: Int,
    target: Int,
) {
    val line = MaterialTheme.colorScheme.primary
    val mark = MaterialTheme.colorScheme.secondary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .testTag("goal-chart"),
        ) {
            val start = Offset(32f, if (today >= target) size.height * 0.28f else size.height * 0.72f)
            val end = Offset(size.width - 32f, if (today >= target) size.height * 0.72f else size.height * 0.28f)
            drawLine(
                color = line,
                start = start,
                end = end,
                strokeWidth = 8f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = mark, radius = 14f, center = start)
            drawCircle(color = line, radius = 14f, center = end)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = stringResource(R.string.goal_today) + " " + today)
            Text(text = target.toString())
        }
    }
}

@Composable
private fun Ruler(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val start = state.rulerMinimum
    val end = if (state.rulerMaximum <= start) start + 1 else state.rulerMaximum
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Slider(
            value = state.displayedTargetWeight.coerceIn(start, end).toFloat(),
            onValueChange = { value ->
                onIntent(OnboardingIntent.SetTargetDisplay(amount = value.toInt()))
            },
            valueRange = start.toFloat()..end.toFloat(),
            modifier = Modifier.testTag("goal-ruler"),
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        ) {
            val ticks = 21
            val color = Color(0xFF01493E)
            for (index in 0 until ticks) {
                val x = size.width * index / (ticks - 1).toFloat()
                val tall = index % 5 == 0
                drawLine(
                    color = color,
                    start = Offset(x, if (tall) 0f else size.height * 0.35f),
                    end = Offset(x, size.height),
                    strokeWidth = if (tall) 3f else 1.5f,
                )
            }
        }
    }
}

@Composable
private fun UnitSwitch(
    kilograms: Boolean,
    heightUnit: String,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val height = if (heightUnit.isEmpty()) "cm" else heightUnit
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UnitButton(
            label = stringResource(R.string.goal_unit_lb),
            selected = !kilograms,
            tag = "goal-unit-lb",
            onClick = {
                onIntent(
                    OnboardingIntent.SetUnits(
                        weightUnit = "lb",
                        waterUnit = "ml",
                        heightUnit = height,
                    ),
                )
            },
        )
        UnitButton(
            label = stringResource(R.string.goal_unit_kg),
            selected = kilograms,
            tag = "goal-unit-kg",
            onClick = {
                onIntent(
                    OnboardingIntent.SetUnits(
                        weightUnit = "kg",
                        waterUnit = "ml",
                        heightUnit = height,
                    ),
                )
            },
        )
    }
}

@Composable
private fun UnitButton(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = Modifier.testTag(tag),
        ) {
            Text(text = label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.testTag(tag),
        ) {
            Text(text = label)
        }
    }
}

@Composable
private fun Stepper(
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onMinus,
            modifier = Modifier
                .weight(1f)
                .testTag(minusTag),
        ) {
            Text(text = stringResource(R.string.goal_minus))
        }
        Button(
            onClick = onPlus,
            modifier = Modifier
                .weight(1f)
                .testTag(plusTag),
        ) {
            Text(text = stringResource(R.string.goal_plus))
        }
    }
}

@Composable
private fun insightLine(
    state: OnboardingState,
    code: String,
): String {
    return stringResource(
        R.string.goal_insight,
        state.ageYears,
        state.bmiWhole,
        state.bmiTenth,
        categoryWord(state.bmiCategory),
        messageWord(code),
    )
}

@Composable
private fun categoryWord(category: String): String {
    val resource = when (category) {
        "underweight" -> R.string.goal_bmi_underweight
        "healthy" -> R.string.goal_bmi_healthy
        "overweight" -> R.string.goal_bmi_overweight
        "obese" -> R.string.goal_bmi_obese
        else -> R.string.goal_bmi_healthy
    }
    return stringResource(resource)
}

@Composable
private fun messageWord(code: String): String {
    val resource = when (code) {
        "underweight_lose" -> R.string.goal_underweight_lose
        "underweight_gain" -> R.string.goal_underweight_gain
        "underweight_shape" -> R.string.goal_underweight_shape
        "healthy_lose" -> R.string.goal_healthy_lose
        "healthy_gain" -> R.string.goal_healthy_gain
        "healthy_shape" -> R.string.goal_healthy_shape
        "overweight_lose" -> R.string.goal_overweight_lose
        "overweight_gain" -> R.string.goal_overweight_gain
        "overweight_shape" -> R.string.goal_overweight_shape
        "obese_lose" -> R.string.goal_obese_lose
        "obese_gain" -> R.string.goal_obese_gain
        "obese_shape" -> R.string.goal_obese_shape
        else -> R.string.goal_overweight_lose
    }
    return stringResource(resource)
}

@Composable
private fun monthName(month: Int): String {
    val resource = when (month) {
        1 -> R.string.goal_month_1
        2 -> R.string.goal_month_2
        3 -> R.string.goal_month_3
        4 -> R.string.goal_month_4
        5 -> R.string.goal_month_5
        6 -> R.string.goal_month_6
        7 -> R.string.goal_month_7
        8 -> R.string.goal_month_8
        9 -> R.string.goal_month_9
        10 -> R.string.goal_month_10
        11 -> R.string.goal_month_11
        else -> R.string.goal_month_12
    }
    return stringResource(resource)
}

@Composable
private fun paceText(
    whole: Int,
    fraction: Int,
): String {
    return stringResource(R.string.goal_pace_value, whole, fraction)
}

private fun goalProgress(step: OnboardingStep): Float {
    return when (step) {
        OnboardingStep.MainGoal -> 0.25f
        OnboardingStep.TargetWeight -> 0.5f
        OnboardingStep.Pace -> 0.75f
        OnboardingStep.Achievable -> 1f
        else -> 0f
    }
}
