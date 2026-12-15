package com.sarmad.mealin.navigation

// Back stack: docs/decisions/2026-12-15-official-navigation-owns-the-back-stack.md
// Motion stays on NavDisplay. A reduced-motion device gets a short fade.

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

fun navMotion(
    reduceMotion: Boolean,
    motion: MotionScheme,
): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform {
    return {
        if (reduceMotion) {
            fadeIn(animationSpec = motion.fastEffectsSpec()) togetherWith
                fadeOut(animationSpec = motion.fastEffectsSpec())
        } else {
            val enter = slideInHorizontally(
                animationSpec = motion.defaultSpatialSpec<IntOffset>(),
            ) { width -> width / 5 } + fadeIn(animationSpec = motion.defaultEffectsSpec())
            val exit = slideOutHorizontally(
                animationSpec = motion.defaultSpatialSpec<IntOffset>(),
            ) { width -> -width / 5 } + fadeOut(animationSpec = motion.defaultEffectsSpec())
            enter togetherWith exit
        }
    }
}
