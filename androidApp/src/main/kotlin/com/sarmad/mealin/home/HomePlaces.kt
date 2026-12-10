package com.sarmad.mealin.home

// Product: docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// One place is visible. There is no navigation library.
// The Today content is passed in. This file does not read a calorie budget.

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sarmad.mealin.R

private enum class HomePlace(
    val label: Int,
    val barTag: String,
    val pageTag: String,
) {
    Today(
        label = R.string.home_place_today,
        barTag = "home-place-today",
        pageTag = "home-place-page-today",
    ),
    Activities(
        label = R.string.home_place_activities,
        barTag = "home-place-activities",
        pageTag = "home-place-page-activities",
    ),
    Add(
        label = R.string.home_place_add,
        barTag = "home-place-add",
        pageTag = "home-place-page-add",
    ),
    Recipes(
        label = R.string.home_place_recipes,
        barTag = "home-place-recipes",
        pageTag = "home-place-page-recipes",
    ),
    Progress(
        label = R.string.home_place_progress,
        barTag = "home-place-progress",
        pageTag = "home-place-page-progress",
    ),
}

@Composable
fun HomePlaces(
    reduceMotion: Boolean,
    onToday: () -> Unit,
    activities: @Composable () -> Unit,
    add: @Composable () -> Unit,
    progress: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    today: @Composable (openAdd: () -> Unit) -> Unit,
) {
    var place by remember { mutableStateOf(HomePlace.Today) }
    val motion = MaterialTheme.motionScheme
    LaunchedEffect(place) {
        if (place == HomePlace.Today) {
            onToday()
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AnimatedContent(
            targetState = place,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                placeTransition(
                    reduceMotion = reduceMotion,
                    motion = motion,
                )
            },
            label = "home-place",
        ) { current ->
            when (current) {
                HomePlace.Today -> today { place = HomePlace.Add }
                HomePlace.Activities -> activities()
                HomePlace.Add -> add()
                HomePlace.Progress -> progress()
                else -> PlacePage(place = current)
            }
        }
        HomeBar(
            place = place,
            onPlace = { selected -> place = selected },
        )
    }
}

@Composable
private fun PlacePage(place: HomePlace) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(place.label),
            modifier = Modifier.testTag(place.pageTag),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun HomeBar(
    place: HomePlace,
    onPlace: (HomePlace) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    ShortNavigationBar(containerColor = scheme.surface) {
        HomePlace.entries.forEach { item ->
            ShortNavigationBarItem(
                selected = place == item,
                onClick = { onPlace(item) },
                icon = { PlaceIcon(place = item) },
                label = { Text(text = stringResource(item.label)) },
                modifier = Modifier.testTag(item.barTag),
                colors = ShortNavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.onPrimaryContainer,
                    selectedTextColor = scheme.primary,
                    selectedIndicatorColor = scheme.primaryContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun PlaceIcon(place: HomePlace) {
    if (place == HomePlace.Add) {
        AddActionIcon()
        return
    }
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(24.dp)) {
        when (place) {
            HomePlace.Today -> {
                drawCircle(
                    color = color,
                    radius = size.minDimension * 0.28f,
                )
            }
            HomePlace.Activities -> drawActivity(color)
            HomePlace.Recipes -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.16f),
                    size = Size(size.width * 0.56f, size.height * 0.68f),
                    cornerRadius = CornerRadius(size.minDimension * 0.12f),
                    style = Stroke(width = size.minDimension * 0.1f),
                )
            }
            HomePlace.Progress -> {
                drawLine(
                    color = color,
                    start = Offset(size.width * 0.18f, size.height * 0.78f),
                    end = Offset(size.width * 0.82f, size.height * 0.22f),
                    strokeWidth = size.minDimension * 0.12f,
                    cap = StrokeCap.Round,
                )
            }
            HomePlace.Add -> Unit
        }
    }
}

private fun DrawScope.drawActivity(color: Color) {
    val inset = size.minDimension * 0.18f
    val stroke = size.minDimension * 0.12f
    val heights = listOf(0.45f, 0.75f, 0.58f)
    val slot = (size.width - inset * 2) / heights.size
    heights.forEachIndexed { index, fraction ->
        val x = inset + slot * index + slot / 2
        val usable = size.height - inset * 2
        drawLine(
            color = color,
            start = Offset(x, size.height - inset),
            end = Offset(x, size.height - inset - usable * fraction),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun AddActionIcon() {
    val fill = MaterialTheme.colorScheme.primary
    val mark = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier = Modifier.size(24.dp)) {
        drawCircle(color = fill)
        val arm = size.minDimension * 0.26f
        val stroke = size.minDimension * 0.12f
        drawLine(
            color = mark,
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = mark,
            start = Offset(center.x, center.y - arm),
            end = Offset(center.x, center.y + arm),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

private fun placeTransition(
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
