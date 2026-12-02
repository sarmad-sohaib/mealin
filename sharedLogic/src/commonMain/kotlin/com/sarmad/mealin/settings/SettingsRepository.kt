package com.sarmad.mealin.settings

// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md
// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md

data class SettingsProfile(
    val heightCm: Int,
    val ageYears: Int,
    val gender: String,
    val activityLevel: String,
    val weightUnit: String,
    val waterUnit: String,
    val heightUnit: String,
    val languageCode: String,
)

interface SettingsRepository {
    fun profile(): SettingsProfile?

    fun setWeightUnit(unit: String)

    fun setWaterUnit(unit: String)

    fun setHeightUnit(unit: String)

    fun setLanguageCode(languageCode: String)

    fun updateGender(gender: String)

    fun updateHeight(heightCm: Int)

    fun updateAge(ageYears: Int)

    fun replaceProfile(
        heightCm: Int,
        ageYears: Int,
        gender: String,
    )
}
