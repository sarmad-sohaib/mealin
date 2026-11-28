package com.sarmad.mealin.nutrition

// Dates: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// formatDateToInt input: docs/decisions/2026-11-29-format-date-to-int-takes-calendar-fields.md

import kotlin.math.abs
import kotlin.math.roundToInt

fun formatDateToInt(
    day: Int,
    month: Int,
    year: Int,
): Int {
    val text = day.toString().padStart(2, '0') +
        month.toString().padStart(2, '0') +
        year.toString().padStart(4, '0')
    return text.toInt()
}

fun Double.roundTo(decimals: Int): Float {
    if (isNaN() || isInfinite()) {
        return 0f
    }
    if (this == 0.0) {
        return 0f
    }
    val negative = this < 0.0
    val rounded = exactDecimal(abs(this)).setScale(decimals)
    if (rounded.digits == "0") {
        return 0f
    }
    val magnitude = rounded.toPlainString().toFloat()
    if (negative) {
        return -magnitude
    }
    return magnitude
}

fun Float.roundTo(decimals: Int): Float {
    require(decimals >= 0) { "Decimal places must be non-negative" }
    return formatHalfUp(this.toDouble(), decimals).toFloat()
}

fun lbsToKg(lbs: Int): Int = (lbs / 2.20462).roundToInt()

fun lbsToKg(lbs: Float): Float = lbs / 2.20462f

fun kgToLbs(kg: Int): Int = (kg * 2.20462).roundToInt()

fun kgToLbs(kg: Double): Double = kg * 2.20462

fun kgToLbs(kg: Float): Float = kg * 2.20462f

fun Double.centimetersToFeetInches(): Pair<Int, Int> {
    val totalInches = (this / 2.54).roundToInt()
    val feet = totalInches / 12
    val inches = totalInches % 12
    return feet to inches
}

fun Double.toFeet(): Double {
    val cmPerInch = 2.54
    val inchesPerFoot = 12.0
    return formatHalfUp(this / cmPerInch / inchesPerFoot, 2).toDouble()
}

fun convertMlToOz(ml: Double): Double = formatHalfUp(ml / 29.5735, 2).toDouble()

fun convertOzToMl(oz: Double): Double = formatHalfUp(oz * 29.5735, 2).toDouble()

fun getWeightForBmi(
    heightCm: Double,
    bmi: Double,
): Double {
    val heightM = heightCm / 100.0
    val weightKg = bmi * heightM * heightM
    return weightKg * 2.20462
}

fun feetInchesToCenti(
    feet: Int,
    inches: Int,
): Double {
    val totalInches = (feet * 12) + inches
    return formatHalfUp(totalInches * 2.54, 2).toDouble()
}

fun cmToFeetInch(cm: Int): Pair<Int, Int> {
    val totalInches = (cm / 2.54).roundToInt()
    val feet = totalInches / 12
    val inches = totalInches % 12
    return feet to inches
}

fun feetInchToCm(
    feet: Int,
    inches: Int,
): Int {
    val totalInches = (feet * 12) + inches
    return (totalInches * 2.54).roundToInt()
}

private class ExactDecimal(
    rawDigits: String,
    val scale: Int,
) {
    val digits: String = stripLeadingZeros(rawDigits)

    fun setScale(newScale: Int): ExactDecimal {
        if (digits == "0") {
            return ExactDecimal("0", 0)
        }
        if (newScale >= scale) {
            return ExactDecimal(digits + "0".repeat(newScale - scale), newScale)
        }
        return ExactDecimal(dividePow10HalfUp(digits, scale - newScale), newScale)
    }

    fun toPlainString(): String {
        if (digits == "0") {
            return "0"
        }
        if (scale <= 0) {
            return digits + "0".repeat(-scale)
        }
        if (digits.length <= scale) {
            return "0." + "0".repeat(scale - digits.length) + digits
        }
        val cut = digits.length - scale
        return digits.substring(0, cut) + "." + digits.substring(cut)
    }
}

private class PlainDecimal(
    val digits: Long,
    val exponent: Int,
    val length: Int,
)

private fun exactDecimal(absolute: Double): ExactDecimal {
    val bits = absolute.toRawBits()
    var exponent = ((bits ushr 52) and 0x7FF).toInt()
    var significand = bits and ((1L shl 52) - 1)
    if (exponent == 0) {
        significand = significand shl 1
        exponent = -1075
    } else {
        significand = significand or (1L shl 52)
        exponent -= 1075
    }
    if (significand == 0L) {
        return ExactDecimal("0", 0)
    }
    while (significand and 1L == 0L) {
        significand = significand shr 1
        exponent++
    }
    var digits = significand.toString()
    if (exponent > 0) {
        repeat(exponent) {
            digits = multiplyByInt(digits, 2)
        }
        return ExactDecimal(digits, 0)
    }
    if (exponent < 0) {
        val scale = -exponent
        repeat(scale) {
            digits = multiplyByInt(digits, 5)
        }
        return ExactDecimal(digits, scale)
    }
    return ExactDecimal(digits, 0)
}

private fun formatHalfUp(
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
    val rounded = abs(value).toPlainDecimal().roundHalfUp(decimals)
    return rounded.toPlain(negative)
}

private fun Double.toPlainDecimal(): PlainDecimal {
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
    return PlainDecimal(
        digits = digits.toLong(),
        exponent = scientificExponent - fractionDigits,
        length = digits.length,
    )
}

private fun PlainDecimal.roundHalfUp(decimals: Int): PlainDecimal {
    val places = length.toLong() + exponent + decimals
    if (length == 0 || places < 0) {
        return PlainDecimal(digits = 0, exponent = 0, length = 1)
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
        return PlainDecimal(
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
    return PlainDecimal(
        digits = nextDigits,
        exponent = nextExponent,
        length = keep,
    )
}

private fun PlainDecimal.toPlain(negative: Boolean): String {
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

private fun multiplyByInt(
    digits: String,
    factor: Int,
): String {
    val out = CharArray(digits.length + 4)
    var carry = 0
    var position = out.size
    var index = digits.lastIndex
    while (index >= 0) {
        val product = (digits[index] - '0') * factor + carry
        position -= 1
        out[position] = '0' + (product % 10)
        carry = product / 10
        index -= 1
    }
    while (carry > 0) {
        position -= 1
        out[position] = '0' + (carry % 10)
        carry /= 10
    }
    return out.concatToString(startIndex = position, endIndex = out.size)
}

private fun addOne(digits: String): String {
    val chars = digits.toCharArray()
    var carry = 1
    var index = chars.lastIndex
    while (index >= 0 && carry > 0) {
        val sum = (chars[index] - '0') + carry
        chars[index] = '0' + (sum % 10)
        carry = sum / 10
        index -= 1
    }
    val increased = chars.concatToString()
    if (carry > 0) {
        return "1$increased"
    }
    return increased
}

private fun dividePow10HalfUp(
    digits: String,
    drop: Int,
): String {
    if (drop <= 0) {
        return stripLeadingZeros(digits)
    }
    if (digits == "0") {
        return "0"
    }
    if (drop >= digits.length) {
        val padded = digits.padStart(drop, '0')
        if (padded[0] >= '5') {
            return "1"
        }
        return "0"
    }
    val cut = digits.length - drop
    val kept = stripLeadingZeros(digits.substring(0, cut))
    if (digits[cut] >= '5') {
        return stripLeadingZeros(addOne(kept))
    }
    return kept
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
