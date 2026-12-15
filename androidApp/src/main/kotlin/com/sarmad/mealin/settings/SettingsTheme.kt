package com.sarmad.mealin.settings

// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// The theme code is light or dark. This file does not convert a unit.

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow

const val installedLightTheme = "light"
const val installedDarkTheme = "dark"

private const val themePreferences = "mealin_settings"
private const val themeKey = "theme"

private val themeFlow = MutableStateFlow<String?>(null)

private val DeepGreen = Color(0xFF01493E)
private val BrightGreen = Color(0xFF22C55E)

@Composable
fun rememberInstalledTheme(): String {
    val context = LocalContext.current.applicationContext
    val stored by themeFlow.collectAsState()
    LaunchedEffect(context) {
        if (themeFlow.value == null) {
            themeFlow.value = readInstalledTheme(context)
        }
    }
    return stored ?: installedLightTheme
}

fun setInstalledTheme(
    context: Context,
    theme: String,
) {
    if (theme != installedLightTheme && theme != installedDarkTheme) {
        return
    }
    context.applicationContext
        .getSharedPreferences(themePreferences, Context.MODE_PRIVATE)
        .edit()
        .putString(themeKey, theme)
        .commit()
    themeFlow.value = theme
}

fun clearInstalledTheme(context: Context) {
    context.applicationContext
        .getSharedPreferences(themePreferences, Context.MODE_PRIVATE)
        .edit()
        .clear()
        .commit()
    themeFlow.value = null
}

fun settingsColorScheme(dark: Boolean): ColorScheme {
    if (!dark) {
        return lightColorScheme(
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
        )
    }
    return darkColorScheme(
        primary = BrightGreen,
        onPrimary = Color(0xFF052E16),
        primaryContainer = DeepGreen,
        onPrimaryContainer = Color(0xFFD7F5E8),
        secondary = BrightGreen,
        onSecondary = Color(0xFF052E16),
        background = Color(0xFF10211E),
        surface = Color(0xFF10211E),
        onSurface = Color(0xFFF4FBF7),
        onSurfaceVariant = Color(0xFFD7F5E8),
    )
}

private fun readInstalledTheme(context: Context): String {
    val stored = context
        .getSharedPreferences(themePreferences, Context.MODE_PRIVATE)
        .getString(themeKey, installedLightTheme)
    if (stored == installedDarkTheme) {
        return installedDarkTheme
    }
    return installedLightTheme
}
