package com.sarmad.mealin.nutrition

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BmiMathTest {

    @Test
    fun bmiFromCentimetresAndPoundsIsZeroWhenEitherValueIsMissing() {
        assertEquals(0f, (null to 154).calculateBMIFromCmAndLbs())
        assertEquals(0f, (175 to null).calculateBMIFromCmAndLbs())
        assertEquals(0f, (null to null).calculateBMIFromCmAndLbs())
    }

    @Test
    fun bmiFromCentimetresAndPoundsUsesTheBmiPoundsFactor() {
        assertEquals(22.809196f, (175 to 154).calculateBMIFromCmAndLbs())
        assertEquals(24.170645f, (170 to 154).calculateBMIFromCmAndLbs())
    }

    @Test
    fun bmiPoundsFactorIsNotThePoundsToKilogramsDivisor() {
        val pounds = 100
        val fromBmiFactor = (100 to pounds).calculateBMIFromCmAndLbs()
        val fromDivisor = lbsToKg(pounds.toFloat())

        assertEquals(45.3592f, fromBmiFactor)
        assertEquals(45.359295f, fromDivisor)
        assertNotEquals(fromBmiFactor, fromDivisor)
    }

    @Test
    fun percentOfZeroIsZero() {
        assertEquals(0f, 25f.percentOf(0))
        assertEquals(0f, (-4f).percentOf(0))
    }

    @Test
    fun percentOfAPositiveTotalIsTheShareTimesOneHundred() {
        assertEquals(25f, 50f.percentOf(200))
        assertEquals(33.333336f, 1f.percentOf(3))
    }

    @Test
    fun weightForBmiUsesThePoundsDivisorConstant() {
        assertEquals(87.77143374999999, getWeightForBmi(heightCm = 175.0, bmi = 13.0))
        assertEquals(405.09892499999995, getWeightForBmi(heightCm = 175.0, bmi = 60.0))
    }
}
