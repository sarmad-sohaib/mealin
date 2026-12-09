package com.sarmad.mealin.home

// Day totals: docs/decisions/2026-12-09-add-food-reads-the-stored-day.md
// The integers are the stored meal calories. This file does not read the catalog.

import com.sarmad.mealin.db.UserDatabase
import kotlin.math.roundToInt

class SqlDelightDayMeals(
    private val user: UserDatabase,
) : DayMeals {
    override fun forDate(date: Int): LoggedDay {
        val rows = user.mealLogQueries.caloriesOnDate(date = date.toLong()).executeAsList()
        var breakfast = 0.0
        var lunch = 0.0
        var dinner = 0.0
        var snacks = 0.0
        rows.forEach { row ->
            when (row.mealType.lowercase()) {
                "breakfast" -> breakfast += row.totalCalories
                "lunch" -> lunch += row.totalCalories
                "dinner" -> dinner += row.totalCalories
                "snack", "snacks" -> snacks += row.totalCalories
            }
        }
        val breakfastCalories = breakfast.roundToInt()
        val lunchCalories = lunch.roundToInt()
        val dinnerCalories = dinner.roundToInt()
        val snackCalories = snacks.roundToInt()
        return LoggedDay(
            eaten = breakfastCalories + lunchCalories + dinnerCalories + snackCalories,
            breakfast = breakfastCalories,
            lunch = lunchCalories,
            dinner = dinnerCalories,
            snacks = snackCalories,
        )
    }
}
