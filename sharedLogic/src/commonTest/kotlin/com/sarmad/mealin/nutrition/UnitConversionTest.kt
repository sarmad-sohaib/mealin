package com.sarmad.mealin.nutrition

import kotlin.test.Test
import kotlin.test.assertEquals

class UnitConversionTest {

    @Test
    fun lbsToKgDividesByThePoundsConstant() {
        assertEquals(70, lbsToKg(154))
        assertEquals(69.85331f, lbsToKg(154f))
        assertEquals(0, lbsToKg(1))
    }

    @Test
    fun kgToLbsMultipliesByThePoundsConstant() {
        assertEquals(154, kgToLbs(70))
        assertEquals(154.3234, kgToLbs(70.0))
        assertEquals(154.3234f, kgToLbs(70f))
        assertEquals(2, kgToLbs(1))
    }

    @Test
    fun centimetresConvertToFeetAndInches() {
        assertEquals(5 to 9, 175.0.centimetersToFeetInches())
        assertEquals(5 to 7, 170.0.centimetersToFeetInches())
        assertEquals(5 to 9, cmToFeetInch(175))
        assertEquals(5 to 7, cmToFeetInch(170))
    }

    @Test
    fun centimetresConvertToADecimalFootValue() {
        assertEquals(5.74, 175.0.toFeet())
        assertEquals(5.58, 170.0.toFeet())
    }

    @Test
    fun feetAndInchesConvertToCentimetres() {
        assertEquals(175.26, feetInchesToCenti(feet = 5, inches = 9))
        assertEquals(170.18, feetInchesToCenti(feet = 5, inches = 7))
        assertEquals(175, feetInchToCm(feet = 5, inches = 9))
        assertEquals(170, feetInchToCm(feet = 5, inches = 7))
    }

    @Test
    fun waterConvertsWithMillilitresPerOunce() {
        assertEquals(47.34, convertMlToOz(1400.0))
        assertEquals(1.0, convertMlToOz(29.5735))
        assertEquals(29.57, convertOzToMl(1.0))
        assertEquals(236.59, convertOzToMl(8.0))
    }
}
