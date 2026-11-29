package com.sarmad.mealin.budget

import kotlin.math.abs
import kotlin.math.roundToInt

// The stored onboarding budget is CreatingPlanFinalFragment's last write:
// maintainWeightView, weeklyWeightLoss, or weeklyWeightGain. Each one formats
// with String.format(Locale.US). commonMain cannot import java.util, so the
// formatter below rounds Double.toString the way that call does. It does not
// call lbsToKg. forMaleBMR divides pounds by 2.20462.

enum class OnboardingSex {
    Male,
    Female,
}

enum class OnboardingGoal {
    LooseWeight,
    MaintainWeight,
    GainWeight,
}

fun calorieBudget(
    sex: OnboardingSex,
    weightLb: Int?,
    heightCm: Int?,
    ageYears: Int?,
    goal: OnboardingGoal,
    targetWeightLb: Int,
    weeks: Int,
): Int {
    val maintenance = maintenanceCalories(
        sex = sex,
        weightLb = weightLb,
        heightCm = heightCm,
        ageYears = ageYears,
    )
    val weight = (weightLb ?: 154).toDouble()
    val target = targetWeightLb.toDouble()
    return when (goal) {
        OnboardingGoal.MaintainWeight -> maintenance.roundToInt()
        OnboardingGoal.LooseWeight -> {
            val perWeek = formatDecimal(
                value = (weight - target) / weeks.toDouble(),
                decimals = 2,
            ).toFloat()
            val deficit = formatDecimal(
                value = (perWeek.toDouble() * 3500) / 7,
                decimals = 2,
            ).toFloat()
            (maintenance - deficit).toInt()
        }
        OnboardingGoal.GainWeight -> {
            val perWeek = formatDecimal(
                value = (target - weight) / weeks.toDouble(),
                decimals = 2,
            ).toFloat()
            val surplus = (perWeek * 3500) / 7
            (maintenance + surplus).toInt()
        }
    }
}

private fun maintenanceCalories(
    sex: OnboardingSex,
    weightLb: Int?,
    heightCm: Int?,
    ageYears: Int?,
): Float {
    val weight = (weightLb ?: 154).toDouble()
    val height = (heightCm ?: 175).toDouble()
    val age = (ageYears ?: 25).toDouble()
    val bmr = when (sex) {
        OnboardingSex.Male ->
            (10 * (weight / 2.20462)) + (6.25 * height) - (5 * age) + 5
        OnboardingSex.Female ->
            (10 * (weight / 2.20462)) + (6.25 * height) - (5 * age) - 161
    }
    return formatDecimal(value = bmr * 1.55, decimals = 1).toFloat()
}

private fun formatDecimal(
    value: Double,
    decimals: Int,
): String {
    if (value.isNaN()) {
        return "NaN"
    }
    if (value == Double.POSITIVE_INFINITY) {
        return "Infinity"
    }
    if (value == Double.NEGATIVE_INFINITY) {
        return "-Infinity"
    }
    val negative = value < 0.0 || value.toRawBits() == (-0.0).toRawBits()
    if (value == 0.0) {
        val zeros = if (decimals == 0) {
            "0"
        } else {
            "0." + "0".repeat(decimals)
        }
        if (negative) {
            return "-$zeros"
        }
        return zeros
    }
    val rounded = abs(value).toDecimalText().roundHalfUp(decimals)
    return rounded.toPlain(negative)
}

private class DecimalText(
    val digits: Long,
    val exponent: Int,
    val length: Int,
)

private fun Double.toDecimalText(): DecimalText {
    val text = toString()
    val exponentMark = text.indexOf('E').let { mark ->
        if (mark >= 0) {
            mark
        } else {
            text.indexOf('e')
        }
    }
    val mantissa: String
    val scientificExponent: Int
    if (exponentMark >= 0) {
        mantissa = text.substring(0, exponentMark)
        scientificExponent = text.substring(exponentMark + 1).toInt()
    } else {
        mantissa = text
        scientificExponent = 0
    }
    val dot = mantissa.indexOf('.')
    val rawDigits: String
    val fractionDigits: Int
    if (dot >= 0) {
        rawDigits = mantissa.substring(0, dot) + mantissa.substring(dot + 1)
        fractionDigits = mantissa.length - dot - 1
    } else {
        rawDigits = mantissa
        fractionDigits = 0
    }
    val digits = stripLeadingZeros(rawDigits)
    return DecimalText(
        digits = digits.toLong(),
        exponent = scientificExponent - fractionDigits,
        length = digits.length,
    )
}

private fun DecimalText.roundHalfUp(decimals: Int): DecimalText {
    val places = length.toLong() + exponent + decimals
    if (length == 0 || places < 0) {
        return DecimalText(digits = 0, exponent = 0, length = 1)
    }
    if (places >= length) {
        return this
    }
    val keep = places.toInt()
    var nextExponent = exponent + length - keep
    val divisor = pow10(length - keep)
    var nextDigits = (digits + (divisor shr 1)) / divisor
    if (keep == 0) {
        if (nextDigits == 0L) {
            nextExponent = 0
        }
        return DecimalText(
            digits = nextDigits,
            exponent = nextExponent,
            length = 1,
        )
    }
    val boundary = pow10(keep)
    if (nextDigits == boundary) {
        nextDigits /= 10
        nextExponent += 1
    }
    return DecimalText(
        digits = nextDigits,
        exponent = nextExponent,
        length = keep,
    )
}

private fun DecimalText.toPlain(negative: Boolean): String {
    val digitText = digits.toString()
    val body = when {
        exponent >= 0 -> digitText + "0".repeat(exponent)
        length + exponent > 0 -> {
            val left = length + exponent
            digitText.substring(0, left) + "." + digitText.substring(left)
        }
        else -> "0." + "0".repeat(-(length + exponent)) + digitText
    }
    if (negative) {
        return "-$body"
    }
    return body
}

private fun stripLeadingZeros(digits: String): String {
    var index = 0
    while (index < digits.length - 1 && digits[index] == '0') {
        index += 1
    }
    if (index == 0) {
        return digits
    }
    return digits.substring(index)
}

private fun pow10(power: Int): Long {
    var value = 1L
    repeat(power) {
        value *= 10
    }
    return value
}
