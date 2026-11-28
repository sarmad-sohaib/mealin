package com.sarmad.mealin.nutrition

fun getCalculatedCalories(
    quantityActual: Float,
    quantityUser: Float,
    gramWeight: Float,
    caloriesActual: Float,
): Float {
    val quantityCalculated = getQuantityCalculated(
        quantityActual = quantityActual,
        quantityUser = quantityUser,
    )
    return caloriesActual * gramWeight * quantityCalculated
}

fun getQuantityCalculated(
    quantityActual: Float,
    quantityUser: Float,
): Float = quantityUser / quantityActual

fun getProteinCalculated(
    quantityActual: Float,
    quantityUser: Float,
    gramWeight: Float,
    proteinActual: Float,
): Float {
    val quantityCalculated = getQuantityCalculated(
        quantityActual = quantityActual,
        quantityUser = quantityUser,
    )
    return proteinActual * gramWeight * quantityCalculated
}

fun getFatCalculated(
    quantityActual: Float,
    quantityUser: Float,
    gramWeight: Float,
    fatActual: Float,
): Float {
    val quantityCalculated = getQuantityCalculated(
        quantityActual = quantityActual,
        quantityUser = quantityUser,
    )
    return fatActual * gramWeight * quantityCalculated
}

fun getCarbohydratesCalculated(
    quantityActual: Float,
    quantityUser: Float,
    gramWeight: Float,
    carbohydratesActual: Float,
): Float {
    val quantityCalculated = getQuantityCalculated(
        quantityActual = quantityActual,
        quantityUser = quantityUser,
    )
    return carbohydratesActual * gramWeight * quantityCalculated
}
