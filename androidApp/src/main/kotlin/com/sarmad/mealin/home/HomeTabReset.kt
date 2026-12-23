package com.sarmad.mealin.home

// Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

val LocalHomeTabReset = compositionLocalOf { 0 }

@Composable
fun PopInnerStackOnTabReset(popToRoot: () -> Unit) {
    val reset = LocalHomeTabReset.current
    var seen by rememberSaveable { mutableIntStateOf(reset) }
    LaunchedEffect(reset) {
        if (reset != seen) {
            popToRoot()
            seen = reset
        }
    }
}
