package com.sarmad.mealin.onboarding

// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers on screen are already on OnboardingState. This screen does not convert them.

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.start.delayAfterTheScreenIsUp
import kotlin.math.roundToInt

private const val planBeatMillis = 2_000L
private val DietStart = Color(0xFF9AEDEA)
private val DietEnd = Color(0xFF01E785)
private val MaleWash = Color(0xFFF5FAFE)
private val FemaleWash = Color(0xFFFFF5F8)

@Composable
fun PlanScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    if (state.step == OnboardingStep.PlanProgress) {
        LaunchedEffect(state.planBeat) {
            delayAfterTheScreenIsUp(planBeatMillis)
            onIntent(OnboardingIntent.AdvancePlan)
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.step != OnboardingStep.PlanProgress && state.step != OnboardingStep.PlanResult) {
            LinearProgressIndicator(
                progress = { planProgress(state.step) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.primaryContainer,
            )
            OutlinedButton(
                onClick = { onIntent(OnboardingIntent.Back) },
                modifier = Modifier.testTag("plan-back"),
            ) {
                Text(text = stringResource(R.string.goal_back))
            }
        }
        AnimatedContent(
            targetState = state.step to state.planBeat,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(animationSpec = motion.fastEffectsSpec()) togetherWith
                        fadeOut(animationSpec = motion.fastEffectsSpec())
                } else {
                    (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                        scaleIn(animationSpec = motion.defaultSpatialSpec(), initialScale = 0.96f)) togetherWith
                        fadeOut(animationSpec = motion.defaultEffectsSpec())
                }
            },
            label = "plan-step",
        ) { (step, _) ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (step) {
                    OnboardingStep.ActivityLevel -> ActivityPage(
                        state = state,
                        onIntent = onIntent,
                    )
                    OnboardingStep.Meals -> MealsPage(
                        state = state,
                        onIntent = onIntent,
                    )
                    OnboardingStep.MealQuality -> DietPage(
                        state = state,
                        onIntent = onIntent,
                    )
                    OnboardingStep.PredictedWeight -> PredictedPage(state = state)
                    OnboardingStep.PlanProgress -> BeatPage(state = state)
                    OnboardingStep.PlanResult -> ResultPage(
                        state = state,
                        onIntent = onIntent,
                    )
                    else -> Unit
                }
            }
        }
        if (
            state.step != OnboardingStep.PlanProgress &&
            state.step != OnboardingStep.PlanResult
        ) {
            Button(
                onClick = { onIntent(OnboardingIntent.Next) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan-next"),
            ) {
                Text(text = stringResource(R.string.onboarding_next))
            }
        }
    }
}

@Composable
private fun ActivityPage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val copy = activityCopy(state.activityStop)
    Text(
        text = stringResource(copy.title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("plan-activity-title"),
    )
    Text(
        text = stringResource(copy.detail),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("plan-activity-detail"),
    )
    StopSlider(
        stop = state.activityStop.coerceIn(1, 4),
        stopCount = 4,
        tag = "plan-activity-slider",
        onStop = { stop ->
            onIntent(OnboardingIntent.SetActivity(activityLevel = activityCode(stop)))
        },
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = stringResource(R.string.plan_sedentary))
        Text(text = stringResource(R.string.plan_highly))
    }
}

@Composable
private fun MealsPage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    Text(
        text = stringResource(R.string.plan_meals_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("plan-meals-title"),
    )
    Text(
        text = stringResource(R.string.plan_meals_count, state.mealCount),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("plan-meal-count"),
    )
    Text(
        text = stringResource(mealDetail(state.mealCount)),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.testTag("plan-meal-detail"),
    )
    PlateRow(count = state.mealCount)
    StopSlider(
        stop = state.mealStop.coerceIn(1, 4),
        stopCount = 4,
        tag = "plan-meal-slider",
        onStop = { stop ->
            onIntent(OnboardingIntent.SetMealStop(stop = stop))
        },
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = stringResource(R.string.plan_less))
        Text(text = stringResource(R.string.plan_more))
    }
}

@Composable
private fun DietPage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val copy = dietCopy(state.dietQuality)
    Text(
        text = stringResource(R.string.plan_diet_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("plan-diet-question"),
    )
    DietRing(stop = state.dietStop)
    Text(
        text = stringResource(copy.title),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.testTag("plan-diet-title"),
    )
    Text(
        text = stringResource(copy.detail),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("plan-diet-detail"),
    )
    StopSlider(
        stop = state.dietStop.coerceIn(1, 5),
        stopCount = 5,
        tag = "plan-diet-slider",
        onStop = { stop ->
            onIntent(OnboardingIntent.SetDietQuality(quality = dietCode(stop)))
        },
    )
}

@Composable
private fun PredictedPage(state: OnboardingState) {
    Text(
        text = stringResource(R.string.plan_predict),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag("plan-predict"),
    )
    Text(
        text = stringResource(R.string.plan_early, state.daysEarly),
        style = MaterialTheme.typography.displaySmall,
        color = Color(0xFF22C55E),
        fontWeight = FontWeight.Bold,
        modifier = Modifier.testTag("plan-early"),
    )
    Text(
        text = stringResource(R.string.plan_early_tail),
        style = MaterialTheme.typography.titleLarge,
    )
    WeightChart(
        today = shownWeight(state),
        target = state.displayedTargetWeight,
        falling = state.goal != "GainWeight",
    )
    Text(
        text = monthName(state.reachMonth) + " " + state.reachDay,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun BeatPage(state: OnboardingState) {
    val headline = when (state.planBeat) {
        2 -> R.string.plan_always
        3 -> R.string.plan_rating
        else -> R.string.plan_users
    }
    val caption = when (state.planBeat) {
        2 -> R.string.plan_ai
        3 -> R.string.plan_rated
        else -> R.string.plan_users_choice
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(headline),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("plan-beat"),
        )
        Text(
            text = stringResource(caption),
            style = MaterialTheme.typography.headlineSmall,
        )
        if (state.planBeat == 2) {
            Text(
                text = stringResource(R.string.plan_support),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.planBeat != 2 && state.planBeat != 3) {
            Text(
                text = stringResource(R.string.plan_generating),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun ResultPage(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val maintain = state.goal == "MaintainWeight"
    Text(
        text = if (maintain) {
            stringResource(R.string.plan_shape)
        } else {
            stringResource(R.string.plan_reach)
        },
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag(if (maintain) "plan-shape" else "plan-reach"),
    )
    WeightChart(
        today = shownWeight(state),
        target = state.displayedTargetWeight,
        falling = state.goal != "GainWeight",
    )
    PersonMark(female = state.gender == "FEMALE")
    FactRow(
        label = stringResource(R.string.plan_goal),
        value = goalName(state.goal),
        valueTag = "plan-goal",
    )
    FactRow(
        label = stringResource(R.string.plan_budget_label),
        value = state.calorieBudget.toString(),
        valueTag = "plan-budget",
        unit = stringResource(R.string.plan_kcal),
    )
    FactRow(
        label = stringResource(R.string.plan_duration_label),
        value = state.durationWeeks.toString(),
        valueTag = "plan-duration",
        unit = stringResource(R.string.plan_weeks),
    )
    FactRow(
        label = stringResource(R.string.plan_water_label),
        value = state.waterTargetMillilitres.toString(),
        valueTag = "plan-water",
        unit = stringResource(R.string.plan_ml),
    )
    Text(
        text = state.displayedTargetWeight.toString(),
        modifier = Modifier.testTag("plan-target"),
    )
    Button(
        onClick = { onIntent(OnboardingIntent.OpenToday) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan-open"),
    ) {
        Text(text = stringResource(R.string.plan_open))
    }
}

@Composable
private fun FactRow(
    label: String,
    value: String,
    valueTag: String,
    unit: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(valueTag),
            )
            if (unit != null && valueTag != "plan-goal") {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StopSlider(
    stop: Int,
    stopCount: Int,
    tag: String,
    onStop: (Int) -> Unit,
) {
    Slider(
        value = stop.toFloat(),
        onValueChange = { value ->
            val next = value.roundToInt().coerceIn(1, stopCount)
            if (next != stop) {
                onStop(next)
            }
        },
        valueRange = 1f..stopCount.toFloat(),
        steps = (stopCount - 2).coerceAtLeast(0),
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun PlateRow(count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count.coerceIn(0, 5)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
        }
    }
}

@Composable
private fun DietRing(stop: Int) {
    val fraction = (stop.coerceIn(0, 5) / 5f)
    val animated by animateFloatAsState(targetValue = fraction, label = "plan-diet-ring")
    Canvas(
        modifier = Modifier
            .size(120.dp)
            .testTag("plan-diet-ring"),
    ) {
        drawArc(
            color = Color(0xFFE5F6F1),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(DietStart, DietEnd)),
            startAngle = -90f,
            sweepAngle = 360f * animated,
            useCenter = false,
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun WeightChart(
    today: Int,
    target: Int,
    falling: Boolean,
) {
    val line = MaterialTheme.colorScheme.primary
    val mark = MaterialTheme.colorScheme.secondary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .testTag("plan-chart"),
        ) {
            val start = Offset(32f, if (falling) size.height * 0.28f else size.height * 0.72f)
            val end = Offset(size.width - 32f, if (falling) size.height * 0.72f else size.height * 0.28f)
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
private fun PersonMark(female: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (female) FemaleWash else MaleWash)
            .testTag("plan-person"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

private data class PlanCopy(
    val title: Int,
    val detail: Int,
)

private fun activityCopy(stop: Int): PlanCopy {
    return when (stop) {
        1 -> PlanCopy(R.string.plan_sedentary, R.string.plan_sedentary_detail)
        2 -> PlanCopy(R.string.plan_lightly, R.string.plan_lightly_detail)
        4 -> PlanCopy(R.string.plan_highly, R.string.plan_highly_detail)
        else -> PlanCopy(R.string.plan_moderate, R.string.plan_moderate_detail)
    }
}

private fun activityCode(stop: Int): String {
    return when (stop) {
        1 -> "MOSTLY_SEATED"
        2 -> "LIGHTLY_ACTIVE"
        4 -> "MOSTLY_WALKING"
        else -> "MODERATE_ACTIVE"
    }
}

private fun dietCopy(quality: String): PlanCopy {
    return when (quality) {
        "HIGHLY_PROCESSED" -> PlanCopy(R.string.plan_processed, R.string.plan_processed_detail)
        "MOSTLY_UNHEALTHY" -> PlanCopy(R.string.plan_unhealthy, R.string.plan_unhealthy_detail)
        "CLEAN_EATING" -> PlanCopy(R.string.plan_clean, R.string.plan_clean_detail)
        "OPTIMIZE" -> PlanCopy(R.string.plan_optimized, R.string.plan_optimized_detail)
        else -> PlanCopy(R.string.plan_balanced, R.string.plan_balanced_detail)
    }
}

private fun dietCode(stop: Int): String {
    return when (stop) {
        1 -> "HIGHLY_PROCESSED"
        2 -> "MOSTLY_UNHEALTHY"
        4 -> "CLEAN_EATING"
        5 -> "OPTIMIZE"
        else -> "BALANCED_ISH"
    }
}

private fun mealDetail(count: Int): Int {
    return when (count) {
        2 -> R.string.plan_meals_2
        4 -> R.string.plan_meals_4
        5 -> R.string.plan_meals_5
        else -> R.string.plan_meals_3
    }
}

@Composable
private fun goalName(goal: String): String {
    val resource = when (goal) {
        "GainWeight" -> R.string.goal_gain
        "MaintainWeight" -> R.string.goal_shape
        else -> R.string.goal_lose
    }
    return stringResource(resource)
}

private fun shownWeight(state: OnboardingState): Int {
    return if (state.weightUnit == "kg") state.displayedWeightKg else state.weightLb
}

private fun planProgress(step: OnboardingStep): Float {
    return when (step) {
        OnboardingStep.ActivityLevel -> 0.25f
        OnboardingStep.Meals -> 0.5f
        OnboardingStep.MealQuality -> 0.75f
        else -> 1f
    }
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
