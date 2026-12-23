package com.sarmad.mealin.start

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// First launch: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// The number on screen is calorieTarget. This file does not add or clamp it.
// Profile: docs/decisions/2026-12-07-profile-is-one-onboarding-step.md
// Plan: docs/decisions/2026-12-08-plan-pages-stay-on-the-onboarding-store.md
// Five places: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Today shows the stored day. This file does not subtract calories.
// First-run Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.foodlog.MealDetailIntent
import com.sarmad.mealin.foodlog.MealDetailState
import com.sarmad.mealin.home.HomeDayIntent
import com.sarmad.mealin.home.HomeDayState
import com.sarmad.mealin.home.HomePlaces
import com.sarmad.mealin.home.TodayBoard
import com.sarmad.mealin.home.TodayWeight
import kotlin.time.Clock
import com.sarmad.mealin.onboarding.OnboardingIntent
import com.sarmad.mealin.onboarding.OnboardingState
import com.sarmad.mealin.onboarding.ProfileScreen
import com.sarmad.mealin.water.WaterIntent
import com.sarmad.mealin.water.WaterState

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)
private const val splashBeatMillis = 1_600L

@Composable
fun StartScreen(
    state: StartState,
    onIntent: (StartIntent) -> Unit,
    profileState: OnboardingState,
    onProfileIntent: (OnboardingIntent) -> Unit,
    homeState: HomeDayState,
    mealState: MealDetailState,
    waterState: WaterState,
    weight: TodayWeight,
    onHomeIntent: (HomeDayIntent) -> Unit,
    onMealIntent: (MealDetailIntent) -> Unit,
    onMealClosed: () -> Unit,
    onWaterIntent: (WaterIntent) -> Unit,
    onWaterClosed: () -> Unit,
    reduceMotion: Boolean,
    activities: @Composable () -> Unit,
    add: @Composable () -> Unit,
    recipes: @Composable () -> Unit,
    progress: @Composable () -> Unit,
    databases: InstalledDatabases,
    clock: Clock,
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
            surface = Color(0xFFF4FBF7),
            onSurface = Color(0xFF10211E),
            onSurfaceVariant = Color(0xFF3E534C),
        ),
    ) {
        val motion = MaterialTheme.motionScheme
        LaunchedEffect(profileState.openToday) {
            if (profileState.openToday) {
                onIntent(StartIntent.OpenSaved)
            }
        }
        BackHandler(enabled = state.step == StartStep.PartOne) {
            onProfileIntent(OnboardingIntent.Back)
        }
        AnimatedContent(
            targetState = state.step,
            modifier = modifier.fillMaxSize(),
            transitionSpec = {
                stepTransition(
                    reduceMotion = reduceMotion,
                    motion = motion,
                )
            },
            label = "start-step",
        ) { step ->
            when (step) {
                StartStep.Splash -> Splash(onIntent = onIntent)
                StartStep.Intro -> Intro(onIntent = onIntent)
                StartStep.PartOne -> ProfileScreen(
                    state = profileState,
                    onIntent = onProfileIntent,
                    reduceMotion = reduceMotion,
                )
                StartStep.Guest -> Guest(
                    state = state,
                    onIntent = onIntent,
                )
                StartStep.Today -> Today(
                    state = homeState,
                    mealState = mealState,
                    waterState = waterState,
                    weight = weight,
                    reduceMotion = reduceMotion,
                    onIntent = onHomeIntent,
                    onMealIntent = onMealIntent,
                    onMealClosed = onMealClosed,
                    onWaterIntent = onWaterIntent,
                    onWaterClosed = onWaterClosed,
                    activities = activities,
                    add = add,
                    recipes = recipes,
                    progress = progress,
                    databases = databases,
                    clock = clock,
                )
            }
        }
    }
}

private fun stepTransition(
    reduceMotion: Boolean,
    motion: MotionScheme,
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(animationSpec = motion.fastEffectsSpec()) togetherWith
            fadeOut(animationSpec = motion.fastEffectsSpec())
    }
    val enter = slideInHorizontally(
        animationSpec = motion.defaultSpatialSpec<IntOffset>(),
    ) { width -> width / 5 } + fadeIn(animationSpec = motion.defaultEffectsSpec())
    val exit = slideOutHorizontally(
        animationSpec = motion.defaultSpatialSpec<IntOffset>(),
    ) { width -> -width / 5 } + fadeOut(animationSpec = motion.defaultEffectsSpec())
    return enter togetherWith exit
}

@Composable
private fun Splash(onIntent: (StartIntent) -> Unit) {
    LaunchedEffect(Unit) {
        delayAfterTheScreenIsUp(splashBeatMillis)
        onIntent(StartIntent.ContinueFromSplash)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepGreen)
            .testTag("start-splash"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(112.dp)) {
                drawCircle(color = Color.White.copy(alpha = 0.16f))
                drawCircle(
                    color = BrightGreen,
                    radius = size.minDimension * 0.28f,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.start_logo),
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
            )
        }
    }
}

@Composable
private fun Intro(onIntent: (StartIntent) -> Unit) {
    val subtitle = buildAnnotatedString {
        append(stringResource(R.string.start_subtitle_lead))
        withStyle(
            SpanStyle(
                color = BrightGreen,
                fontWeight = FontWeight.SemiBold,
            ),
        ) {
            append(stringResource(R.string.start_personalized))
        }
        append(stringResource(R.string.start_subtitle_tail))
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.start_welcome),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = { onIntent(StartIntent.StartNow) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.start_start_now))
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { onIntent(StartIntent.ContinueAsGuest) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.start_guest))
        }
    }
}

@Composable
private fun Guest(
    state: StartState,
    onIntent: (StartIntent) -> Unit,
) {
    val minus = stringResource(R.string.start_minus)
    val plus = stringResource(R.string.start_plus)
    val presets = listOf(
        GuestPreset.Low to R.string.start_low,
        GuestPreset.Medium to R.string.start_medium,
        GuestPreset.High to R.string.start_high,
    )
    val band = when (state.band) {
        GuestCalorieBand.Losing -> stringResource(R.string.start_losing, state.calorieTarget)
        GuestCalorieBand.Maintaining -> stringResource(R.string.start_maintaining, state.calorieTarget)
        GuestCalorieBand.Gaining -> stringResource(R.string.start_gaining, state.calorieTarget)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.start_guest_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.start_guest_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(28.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                presets.forEachIndexed { index, (preset, label) ->
                    SegmentedButton(
                        selected = state.preset == preset,
                        onClick = { onIntent(StartIntent.SelectPreset(preset = preset)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = presets.size,
                        ),
                        icon = {},
                        label = { Text(text = stringResource(label)) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(36.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                FilledIconButton(
                    onClick = { onIntent(StartIntent.AdjustCalories(delta = -100)) },
                    modifier = Modifier.semantics { contentDescription = minus },
                ) {
                    Text(text = "−", style = MaterialTheme.typography.headlineMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.calorieTarget.toString(),
                        modifier = Modifier.testTag("start-calories"),
                        style = MaterialTheme.typography.displayLarge,
                        color = BrightGreen,
                    )
                    Text(
                        text = stringResource(R.string.start_kcal_day),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledIconButton(
                    onClick = { onIntent(StartIntent.AdjustCalories(delta = 100)) },
                    modifier = Modifier.semantics { contentDescription = plus },
                ) {
                    Text(text = "+", style = MaterialTheme.typography.headlineMedium)
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = band,
                modifier = Modifier.testTag("start-band"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Button(
            onClick = { onIntent(StartIntent.ConfirmGuest) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.start_lets_go))
        }
    }
}

@Composable
private fun Today(
    state: HomeDayState,
    mealState: MealDetailState,
    waterState: WaterState,
    weight: TodayWeight,
    reduceMotion: Boolean,
    onIntent: (HomeDayIntent) -> Unit,
    onMealIntent: (MealDetailIntent) -> Unit,
    onMealClosed: () -> Unit,
    onWaterIntent: (WaterIntent) -> Unit,
    onWaterClosed: () -> Unit,
    activities: @Composable () -> Unit,
    add: @Composable () -> Unit,
    recipes: @Composable () -> Unit,
    progress: @Composable () -> Unit,
    databases: InstalledDatabases,
    clock: Clock,
) {
    HomePlaces(
        reduceMotion = reduceMotion,
        onToday = { onIntent(HomeDayIntent.ShowDay(date = state.date)) },
        activities = activities,
        add = add,
        recipes = recipes,
        progress = progress,
        today = { openAdd ->
            TodayBoard(
                state = state,
                weight = weight,
                mealState = mealState,
                waterState = waterState,
                reduceMotion = reduceMotion,
                onIntent = onIntent,
                onMealIntent = onMealIntent,
                onMealClosed = onMealClosed,
                onWaterIntent = onWaterIntent,
                onWaterClosed = onWaterClosed,
                onOpenAdd = openAdd,
                databases = databases,
                clock = clock,
            )
        },
    )
}
