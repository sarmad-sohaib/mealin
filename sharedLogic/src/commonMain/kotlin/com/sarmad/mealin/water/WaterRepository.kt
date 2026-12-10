package com.sarmad.mealin.water

// Constructor injection: docs/decisions/2026-11-27-constructor-injection.md

interface WaterRepository {
    fun containers(): List<WaterContainer>

    fun consumedMillilitres(date: Int): Int

    fun logWater(
        containerId: Long,
        date: Int,
        atEpochMillis: Long,
    )

    fun updateContainer(
        containerId: Long,
        name: String,
        millilitres: Int,
        atEpochMillis: Long,
    ) = Unit

    fun goalMillilitres(): Int
}
