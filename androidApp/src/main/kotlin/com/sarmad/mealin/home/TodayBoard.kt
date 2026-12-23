package com.sarmad.mealin.home

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The numbers on screen are already on HomeDayState and TodayWeight.
// This file does not subtract calories and does not convert pounds.
// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// Back stack: docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.sarmad.mealin.R
import kotlin.time.Clock
import com.sarmad.mealin.navigation.navMotion
import com.sarmad.mealin.navigation.pop
import com.sarmad.mealin.navigation.popToRoot
import kotlinx.serialization.Serializable
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.foodlog.MealDetailIntent
import com.sarmad.mealin.settings.InstalledSettings
import com.sarmad.mealin.settings.installedDarkTheme
import com.sarmad.mealin.settings.rememberInstalledTheme
import com.sarmad.mealin.settings.settingsColorScheme
import com.sarmad.mealin.foodlog.MealDetailScreen
import com.sarmad.mealin.foodlog.MealDetailState
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.water.WaterIntent
import com.sarmad.mealin.water.WaterScreen
import com.sarmad.mealin.water.WaterState
import java.time.LocalDate

private sealed interface TodayPlace {
    data object Day : TodayPlace

    data object Water : TodayPlace

    data class Meal(
        val type: String,
    ) : TodayPlace

    data object Settings : TodayPlace

    data object WeighIn : TodayPlace
}

@Serializable
private sealed interface TodayKey : NavKey {
    @Serializable
    data object Day : TodayKey

    @Serializable
    data object Water : TodayKey

    @Serializable
    data class Meal(
        val type: String,
    ) : TodayKey

    @Serializable
    data object Settings : TodayKey

    @Serializable
    data object WeighIn : TodayKey
}

private fun TodayPlace.toKey(): TodayKey {
    return when (this) {
        TodayPlace.Day -> TodayKey.Day
        TodayPlace.Water -> TodayKey.Water
        is TodayPlace.Meal -> TodayKey.Meal(type = type)
        TodayPlace.Settings -> TodayKey.Settings
        TodayPlace.WeighIn -> TodayKey.WeighIn
    }
}

@Composable
fun TodayBoard(
    state: HomeDayState,
    weight: TodayWeight,
    mealState: MealDetailState,
    waterState: WaterState,
    reduceMotion: Boolean,
    onIntent: (HomeDayIntent) -> Unit,
    onMealIntent: (MealDetailIntent) -> Unit,
    onMealClosed: () -> Unit,
    onWaterIntent: (WaterIntent) -> Unit,
    onWaterClosed: () -> Unit,
    onOpenAdd: () -> Unit,
    databases: InstalledDatabases,
    clock: Clock,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(TodayKey.Day)
    PopInnerStackOnTabReset {
        val top = backStack.lastOrNull()
        when (top) {
            TodayKey.Water -> onWaterClosed()
            is TodayKey.Meal -> onMealClosed()
            else -> Unit
        }
        backStack.popToRoot()
    }
    val leave: () -> Unit = {
        val top = backStack.lastOrNull()
        when (top) {
            TodayKey.Water -> onWaterClosed()
            is TodayKey.Meal -> onMealClosed()
            else -> Unit
        }
        backStack.pop()
    }
    val theme = rememberInstalledTheme()
    MaterialExpressiveTheme(
        colorScheme = settingsColorScheme(dark = theme == installedDarkTheme),
    ) {
        val transition = navMotion(
            reduceMotion = reduceMotion,
            motion = MaterialTheme.motionScheme,
        )
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                onBack = leave,
                transitionSpec = transition,
                popTransitionSpec = transition,
                entryProvider = entryProvider {
                    entry<TodayKey.Day> {
                        DayDashboard(
                            state = state,
                            weight = weight,
                            theme = theme,
                            reduceMotion = reduceMotion,
                            onIntent = onIntent,
                            onOpenAdd = onOpenAdd,
                            onPlace = { place -> backStack.add(place.toKey()) },
                        )
                    }
                    entry<TodayKey.Water> {
                        WaterScreen(
                            state = waterState,
                            onIntent = onWaterIntent,
                            onBack = leave,
                            reduceMotion = reduceMotion,
                        )
                    }
                    entry<TodayKey.Meal> { current ->
                        LaunchedEffect(current.type, state.date) {
                            onMealIntent(
                                MealDetailIntent.Show(
                                    mealType = current.type,
                                    date = state.date,
                                ),
                            )
                        }
                        MealDetailScreen(
                            title = stringResource(mealCaption(current.type)),
                            state = mealState,
                            onIntent = onMealIntent,
                            onBack = leave,
                        )
                    }
                    entry<TodayKey.Settings> {
                        InstalledSettings(
                            databases = databases,
                            clock = clock,
                            reduceMotion = reduceMotion,
                            onBack = { backStack.pop() },
                        )
                    }
                    entry<TodayKey.WeighIn> {
                        StoredPlace(
                            title = stringResource(R.string.home_weigh_in),
                            titleTag = "today-page-weigh-in",
                            value = weight.currentLb.toString(),
                            valueTag = "today-page-weight",
                            onBack = { backStack.pop() },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun DayDashboard(
    state: HomeDayState,
    weight: TodayWeight,
    theme: String,
    reduceMotion: Boolean,
    onIntent: (HomeDayIntent) -> Unit,
    onOpenAdd: () -> Unit,
    onPlace: (TodayPlace) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.start_today),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onOpenAdd,
                modifier = Modifier.testTag("today-open-add"),
            ) {
                Text(text = stringResource(R.string.home_place_add))
            }
            TextButton(
                onClick = { onPlace(TodayPlace.Settings) },
                modifier = Modifier.testTag("today-settings"),
            ) {
                Text(text = stringResource(R.string.home_settings))
            }
        }
        Text(
            text = stringResource(R.string.settings_value, theme),
            modifier = Modifier.testTag("today-theme"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DayStrip(
            selected = state.date,
            onShowDay = { date -> onIntent(HomeDayIntent.ShowDay(date = date)) },
        )
        CalorieCard(state = state)
        MealRow(
            caption = R.string.home_caption_breakfast,
            calories = state.breakfast,
            rowTag = "today-meal-breakfast",
            valueTag = "today-breakfast",
            onClick = { onPlace(TodayPlace.Meal(type = "breakfast")) },
        )
        MealRow(
            caption = R.string.home_caption_lunch,
            calories = state.lunch,
            rowTag = "today-meal-lunch",
            valueTag = "today-lunch",
            onClick = { onPlace(TodayPlace.Meal(type = "lunch")) },
        )
        MealRow(
            caption = R.string.home_caption_dinner,
            calories = state.dinner,
            rowTag = "today-meal-dinner",
            valueTag = "today-dinner",
            onClick = { onPlace(TodayPlace.Meal(type = "dinner")) },
        )
        MealRow(
            caption = R.string.home_caption_snacks,
            calories = state.snacks,
            rowTag = "today-meal-snacks",
            valueTag = "today-snacks",
            onClick = { onPlace(TodayPlace.Meal(type = "snack")) },
        )
        MealRow(
            caption = R.string.home_caption_water,
            calories = state.waterMillilitres,
            rowTag = "today-open-water",
            valueTag = "today-water",
            onClick = { onPlace(TodayPlace.Water) },
        )
        WeightCard(
            weight = weight,
            reduceMotion = reduceMotion,
            onWeighIn = { onPlace(TodayPlace.WeighIn) },
        )
    }
}

@Composable
private fun DayStrip(
    selected: Int,
    onShowDay: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today-day-strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        dayStrip(selected).forEach { date ->
            DayChip(
                date = date,
                selected = date == selected,
                onShowDay = onShowDay,
            )
        }
    }
}

@Composable
private fun RowScope.DayChip(
    date: Int,
    selected: Boolean,
    onShowDay: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val background = if (selected) scheme.primary else scheme.surfaceContainerLow
    val content = if (selected) scheme.onPrimary else scheme.onSurface
    Box(
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(onClick = { onShowDay(date) })
            .then(if (selected) Modifier else Modifier.testTag("today-day")),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = dayLabel(date),
            color = content,
            style = MaterialTheme.typography.titleSmall,
            modifier = if (selected) Modifier.testTag("today-day-selected") else Modifier,
        )
    }
}

@Composable
private fun CalorieCard(state: HomeDayState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CountColumn(
            caption = R.string.home_caption_eaten,
            value = state.eaten.toString(),
            valueTag = "today-eaten",
            emphasize = false,
        )
        CountColumn(
            caption = R.string.home_caption_burned,
            value = state.burned.toString(),
            valueTag = "today-burned",
            emphasize = false,
        )
        CountColumn(
            caption = R.string.home_caption_remaining,
            value = state.remaining.toString(),
            valueTag = "start-today-calories",
            emphasize = true,
        )
    }
}

@Composable
private fun RowScope.CountColumn(
    caption: Int,
    value: String,
    valueTag: String,
    emphasize: Boolean,
) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(caption),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            modifier = Modifier.testTag(valueTag),
            style = if (emphasize) {
                MaterialTheme.typography.headlineMedium
            } else {
                MaterialTheme.typography.titleLarge
            },
            color = if (emphasize) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun MealRow(
    caption: Int,
    calories: Int,
    rowTag: String,
    valueTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag(rowTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(caption),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = calories.toString(),
            modifier = Modifier.testTag(valueTag),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun WeightCard(
    weight: TodayWeight,
    reduceMotion: Boolean,
    onWeighIn: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.home_weight),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        WeightLine(
            current = weight.currentLb,
            target = weight.targetLb,
            reduceMotion = reduceMotion,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = weight.currentLb.toString(),
                modifier = Modifier.testTag("today-current-weight"),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onWeighIn,
                modifier = Modifier.testTag("today-weigh-in"),
            ) {
                Text(text = stringResource(R.string.home_weigh_in))
            }
        }
    }
}

@Composable
private fun WeightLine(
    current: Int,
    target: Int,
    reduceMotion: Boolean,
) {
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "today-weight-line",
    )
    val line = MaterialTheme.colorScheme.primary
    val mark = MaterialTheme.colorScheme.secondary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .testTag("today-weight-chart"),
    ) {
        val startY = chartY(value = current, current = current, target = target, height = size.height)
        val endY = chartY(value = target, current = current, target = target, height = size.height)
        val start = Offset(x = 24f, y = startY)
        val end = Offset(x = size.width - 24f, y = endY)
        val drawn = Offset(
            x = start.x + (end.x - start.x) * reveal,
            y = start.y + (end.y - start.y) * reveal,
        )
        drawLine(
            color = line,
            start = start,
            end = drawn,
            strokeWidth = 8f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = mark, radius = 10f, center = start)
        if (reveal > 0.98f) {
            drawCircle(color = line, radius = 10f, center = end)
        }
    }
}

@Composable
private fun StoredPlace(
    title: String,
    onBack: () -> Unit,
    titleTag: String? = null,
    value: String? = null,
    valueTag: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("today-back"),
        ) {
            Text(text = stringResource(R.string.home_back))
        }
        Text(
            text = title,
            modifier = if (titleTag == null) Modifier else Modifier.testTag(titleTag),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (value != null && valueTag != null) {
            Text(
                text = value,
                modifier = Modifier.testTag(valueTag),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

private fun mealCaption(type: String): Int {
    return when (type) {
        "lunch" -> R.string.home_caption_lunch
        "dinner" -> R.string.home_caption_dinner
        "snack" -> R.string.home_caption_snacks
        else -> R.string.home_caption_breakfast
    }
}

private fun dayStrip(selected: Int): List<Int> {
    val parsed = parseDay(selected) ?: return listOf(selected)
    return (-3..3).map { offset ->
        val next = parsed.plusDays(offset.toLong())
        formatDateToInt(
            day = next.dayOfMonth,
            month = next.monthValue,
            year = next.year,
        )
    }
}

private fun dayLabel(date: Int): String {
    return parseDay(date)?.dayOfMonth?.toString() ?: date.toString()
}

private fun parseDay(date: Int): LocalDate? {
    val text = date.toString().padStart(8, '0')
    val day = text.substring(0, 2).toIntOrNull() ?: return null
    val month = text.substring(2, 4).toIntOrNull() ?: return null
    val year = text.substring(4, 8).toIntOrNull() ?: return null
    return runCatching { LocalDate.of(year, month, day) }.getOrNull()
}

private fun chartY(
    value: Int,
    current: Int,
    target: Int,
    height: Float,
): Float {
    if (current == 0 && target == 0) {
        return height * 0.55f
    }
    val high = maxOf(current, target).coerceAtLeast(1).toFloat()
    return height * (0.82f - 0.64f * (value.toFloat() / high))
}
