import Foundation

// Settings: docs/decisions/2026-12-15-today-opens-the-settings-destinations.md
// The theme code is light or dark. This file does not convert a unit.

let installedLightTheme = "light"
let installedDarkTheme = "dark"

private let settingsThemeKey = "settings_theme"
private var clearedSettingsTheme = false

func readSettingsTheme() -> String {
    if !clearedSettingsTheme && ProcessInfo.processInfo.arguments.contains("-ResetSettingsTheme") {
        UserDefaults.standard.removeObject(forKey: settingsThemeKey)
        clearedSettingsTheme = true
    }
    let stored = UserDefaults.standard.string(forKey: settingsThemeKey)
    if stored == installedDarkTheme {
        return installedDarkTheme
    }
    return installedLightTheme
}

func writeSettingsTheme(_ theme: String) {
    guard theme == installedLightTheme || theme == installedDarkTheme else {
        return
    }
    UserDefaults.standard.set(theme, forKey: settingsThemeKey)
}
