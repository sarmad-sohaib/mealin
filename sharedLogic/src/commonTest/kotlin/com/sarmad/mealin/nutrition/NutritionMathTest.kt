package com.sarmad.mealin.nutrition

// Business rules: docs/decisions/2026-11-27-test-strategy.md

import kotlin.test.Test
import kotlin.test.assertEquals

class NutritionMathTest {

    @Test
    fun quantityCalculatedIsUserQuantityDividedByActualQuantity() {
        assertEquals(
            1f,
            getQuantityCalculated(quantityActual = 1f, quantityUser = 1f),
        )
        assertEquals(
            0.5f,
            getQuantityCalculated(quantityActual = 100f, quantityUser = 50f),
        )
    }

    @Test
    fun calculatedCaloriesScaleTheServing() {
        assertEquals(
            105.02f,
            getCalculatedCalories(
                quantityActual = 1f,
                quantityUser = 1f,
                gramWeight = 1.18f,
                caloriesActual = 89f,
            ),
        )
        assertEquals(
            44.5f,
            getCalculatedCalories(
                quantityActual = 100f,
                quantityUser = 50f,
                gramWeight = 1f,
                caloriesActual = 89f,
            ),
        )
    }

    @Test
    fun calculatedProteinScalesTheServing() {
        assertEquals(
            1.2861999f,
            getProteinCalculated(
                quantityActual = 1f,
                quantityUser = 1f,
                gramWeight = 1.18f,
                proteinActual = 1.09f,
            ),
        )
        assertEquals(
            0.545f,
            getProteinCalculated(
                quantityActual = 100f,
                quantityUser = 50f,
                gramWeight = 1f,
                proteinActual = 1.09f,
            ),
        )
    }

    @Test
    fun calculatedFatScalesTheServing() {
        assertEquals(
            0.3894f,
            getFatCalculated(
                quantityActual = 1f,
                quantityUser = 1f,
                gramWeight = 1.18f,
                fatActual = 0.33f,
            ),
        )
        assertEquals(
            0.165f,
            getFatCalculated(
                quantityActual = 100f,
                quantityUser = 50f,
                gramWeight = 1f,
                fatActual = 0.33f,
            ),
        )
    }

    @Test
    fun calculatedCarbohydratesScaleTheServing() {
        assertEquals(
            26.951199f,
            getCarbohydratesCalculated(
                quantityActual = 1f,
                quantityUser = 1f,
                gramWeight = 1.18f,
                carbohydratesActual = 22.84f,
            ),
        )
        assertEquals(
            11.42f,
            getCarbohydratesCalculated(
                quantityActual = 100f,
                quantityUser = 50f,
                gramWeight = 1f,
                carbohydratesActual = 22.84f,
            ),
        )
    }
}
