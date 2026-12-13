package com.sarmad.mealin.camera

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Recognizer: docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md
// Camera: docs/decisions/2026-12-07-camera-screen-collects-a-shared-store.md
// Log: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// The screen shows logged.calories. Each row is scaled with the nutrition functions.

import com.sarmad.mealin.barcode.StoredFoodLog
import com.sarmad.mealin.foodlog.LoggedFood
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.nutrition.getCalculatedCalories
import com.sarmad.mealin.nutrition.getCarbohydratesCalculated
import com.sarmad.mealin.nutrition.getFatCalculated
import com.sarmad.mealin.nutrition.getProteinCalculated
import com.sarmad.mealin.recognizer.FoodRecognizer
import com.sarmad.mealin.recognizer.RecognizedFood
import com.sarmad.mealin.recognizer.RecognizerResult
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

const val recognizedFoodId = 100_001L

const val recognizedServingId = 1L

class CameraState(
    val prompt: String = "",
    val photo: ByteArray = byteArrayOf(),
    val result: RecognizerResult? = null,
    val logged: LoggedFood? = null,
)

sealed interface CameraIntent {
    data class Describe(
        val prompt: String,
    ) : CameraIntent

    class Scan(
        val photo: ByteArray,
    ) : CameraIntent

    data class Log(
        val mealType: String,
    ) : CameraIntent
}

class CameraStore(
    private val recognizer: FoodRecognizer,
    private val storedLog: StoredFoodLog?,
    private val clock: Clock,
) {
    constructor(recognizer: FoodRecognizer) : this(
        recognizer = recognizer,
        storedLog = null,
        clock = Clock.System,
    )

    private val stateFlow = MutableStateFlow(CameraState())
    val state: StateFlow<CameraState> = stateFlow.asStateFlow()

    suspend fun apply(intent: CameraIntent) {
        when (intent) {
            is CameraIntent.Describe -> describe(intent.prompt)
            is CameraIntent.Scan -> scan(intent.photo)
            is CameraIntent.Log -> log(mealType = intent.mealType)
        }
    }

    private suspend fun describe(prompt: String) {
        val text = prompt.trim()
        if (text.isEmpty()) {
            return
        }
        val current = stateFlow.value
        stateFlow.value = CameraState(
            prompt = text,
            photo = current.photo,
            result = recognizer.describe(prompt = text),
        )
    }

    private suspend fun scan(photo: ByteArray) {
        val current = stateFlow.value
        stateFlow.value = CameraState(
            prompt = current.prompt,
            photo = photo,
            result = recognizer.scan(photo = photo),
        )
    }

    private fun log(mealType: String) {
        val type = mealType.trim()
        if (type.isEmpty()) {
            return
        }
        val current = stateFlow.value
        val foods = current.result as? RecognizerResult.Foods ?: return
        if (foods.rows.isEmpty()) {
            return
        }
        val writer = storedLog ?: return
        val snapshot = snapshot(rows = foods.rows)
        val instant = clock.now()
        val logged = writer.log(
            mealType = type,
            foodId = recognizedFoodId,
            servingId = recognizedServingId,
            quantity = 1f,
            calories = snapshot.calories,
            protein = snapshot.protein,
            fat = snapshot.fat,
            carbohydrates = snapshot.carbohydrates,
            atEpochMillis = instant.toEpochMilliseconds(),
            date = cameraDate(instant),
        )
        stateFlow.value = CameraState(
            prompt = current.prompt,
            photo = current.photo,
            result = current.result,
            logged = logged,
        )
    }
}

private data class MacroSnapshot(
    val calories: Float,
    val protein: Float,
    val fat: Float,
    val carbohydrates: Float,
)

private fun snapshot(rows: List<RecognizedFood>): MacroSnapshot {
    return rows.fold(
        MacroSnapshot(
            calories = 0f,
            protein = 0f,
            fat = 0f,
            carbohydrates = 0f,
        ),
    ) { total, row ->
        MacroSnapshot(
            calories = total.calories + row.scaledCalories(),
            protein = total.protein + row.scaledProtein(),
            fat = total.fat + row.scaledFat(),
            carbohydrates = total.carbohydrates + row.scaledCarbohydrates(),
        )
    }
}

private fun RecognizedFood.scaledCalories(): Float {
    return getCalculatedCalories(
        quantityActual = perHundredGrams,
        quantityUser = grams,
        gramWeight = oneGram,
        caloriesActual = caloriesPer100g,
    )
}

private fun RecognizedFood.scaledProtein(): Float {
    return getProteinCalculated(
        quantityActual = perHundredGrams,
        quantityUser = grams,
        gramWeight = oneGram,
        proteinActual = proteinPer100g,
    )
}

private fun RecognizedFood.scaledFat(): Float {
    return getFatCalculated(
        quantityActual = perHundredGrams,
        quantityUser = grams,
        gramWeight = oneGram,
        fatActual = fatPer100g,
    )
}

private fun RecognizedFood.scaledCarbohydrates(): Float {
    return getCarbohydratesCalculated(
        quantityActual = perHundredGrams,
        quantityUser = grams,
        gramWeight = oneGram,
        carbohydratesActual = carbsPer100g,
    )
}

private fun cameraDate(instant: Instant): Int {
    val date = instant.toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}

private const val perHundredGrams = 100f

private const val oneGram = 1f
