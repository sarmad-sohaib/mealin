package com.sarmad.mealin.nutrition

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RoundingTest {

    @Test
    fun doubleRoundToRoundsTheExactValueHalfUp() {
        assertEquals(1.0f, 1.005.roundTo(2))
        assertEquals(1.3f, 1.25.roundTo(1))
        assertEquals(-1.3f, (-1.25).roundTo(1))
        assertEquals(0.3f, (0.1 + 0.2).roundTo(2))
    }

    @Test
    fun doubleRoundToMapsNanAndInfinityToZero() {
        assertEquals(0f, Double.NaN.roundTo(2))
        assertEquals(0f, Double.POSITIVE_INFINITY.roundTo(2))
        assertEquals(0f, Double.NEGATIVE_INFINITY.roundTo(2))
    }

    @Test
    fun floatRoundToRoundsHalfUp() {
        assertEquals(1.0f, 1.005f.roundTo(2))
        assertEquals(1.3f, 1.25f.roundTo(1))
        assertEquals(-1.3f, (-1.25f).roundTo(1))
    }

    @Test
    fun floatRoundToKeepsNanAndInfinity() {
        assertTrue(Float.NaN.roundTo(2).isNaN())
        assertEquals(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY.roundTo(2))
        assertEquals(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY.roundTo(2))
    }

    @Test
    fun floatRoundToRejectsANegativeDecimalCount() {
        val error = assertFailsWith<IllegalArgumentException> {
            1.25f.roundTo(-1)
        }

        assertEquals("Decimal places must be non-negative", error.message)
    }
}
