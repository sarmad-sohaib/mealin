package com.sarmad.mealin.nutrition

// formatDateToInt input: docs/decisions/2026-11-29-format-date-to-int-takes-calendar-fields.md
// kotlinx-datetime stays on task 013: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md

import kotlin.test.Test
import kotlin.test.assertEquals

class DateMathTest {

    @Test
    fun formatDateToIntWritesDayMonthYear() {
        assertEquals(
            29112026,
            formatDateToInt(day = 29, month = 11, year = 2026),
        )
    }

    @Test
    fun formatDateToIntPadsASingleDigitDayAndMonth() {
        assertEquals(
            5012024,
            formatDateToInt(day = 5, month = 1, year = 2024),
        )
        assertEquals(
            1012000,
            formatDateToInt(day = 1, month = 1, year = 2000),
        )
    }

    @Test
    fun formatDateToIntKeepsATwoDigitDay() {
        assertEquals(
            15012024,
            formatDateToInt(day = 15, month = 1, year = 2024),
        )
    }
}
