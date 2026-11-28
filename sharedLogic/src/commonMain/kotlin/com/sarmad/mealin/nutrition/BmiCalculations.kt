package com.sarmad.mealin.nutrition

fun Pair<Int?, Int?>.calculateBMIFromCmAndLbs(): Float {
    val (heightInCm, weightInLbs) = this
    if (heightInCm == null || weightInLbs == null) {
        return 0f
    }
    val heightInMeters = heightInCm.toFloat() / 100f
    val weightInKg = weightInLbs.toFloat() * 0.453592f
    return weightInKg / (heightInMeters * heightInMeters)
}

fun Float.percentOf(total: Int): Float {
    if (total == 0) {
        return 0f
    }
    return (this / total) * 100
}
