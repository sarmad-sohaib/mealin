package com.sarmad.mealin.onboarding

// Profile rows: docs/decisions/2026-12-01-profile-rows-are-user-database-version-2.md

data class SavedProfile(
    val id: Long,
    val heightCm: Int,
    val ageYears: Int,
    val gender: String,
    val activityLevel: String,
    val weightUnit: String,
    val waterUnit: String,
    val heightUnit: String,
    val languageCode: String,
    val calorieBudget: Int,
    val waterTargetMillilitres: Int,
    val targetWeightLb: Int,
    val goal: String? = null,
    val currentWeightLb: Int? = null,
    val targetDate: Int? = null,
    val loggedAtEpochMillis: Long = 0L,
    val logDate: Int? = null,
)

interface OnboardingRepository {
    fun profile(): SavedProfile?

    fun insertProfile(profile: SavedProfile?)
}
