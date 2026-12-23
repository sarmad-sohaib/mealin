package com.sarmad.mealin.camera

// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// The journey passes a fixed recognizer. A normal launch does not call Gemini.

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.sarmad.mealin.barcode.SqlDelightStoredFoodLog
import com.sarmad.mealin.db.InstalledDatabases
import com.sarmad.mealin.recognizer.FoodRecognizer
import com.sarmad.mealin.recognizer.RecognizedFood
import com.sarmad.mealin.recognizer.RecognizerError
import com.sarmad.mealin.recognizer.RecognizerResult
import kotlin.time.Clock

const val cameraFixedExtra = "mealin.camera.fixed"

private val recordedPhoto = byteArrayOf(1, 2, 3)

fun recordedCameraPhoto(): ByteArray = recordedPhoto

fun makeCameraStore(
    databases: InstalledDatabases,
    context: Context,
    clock: Clock,
): CameraStore {
    val fixed = context.cameraActivity().intent.getBooleanExtra(cameraFixedExtra, false)
    val recognizer: FoodRecognizer = if (fixed) {
        FixedFoodRecognizer()
    } else {
        ClosedFoodRecognizer()
    }
    return CameraStore(
        recognizer = recognizer,
        storedLog = SqlDelightStoredFoodLog(user = databases.user),
        clock = clock,
    )
}

private class FixedFoodRecognizer : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult = oats()

    override suspend fun scan(photo: ByteArray): RecognizerResult = oats()

    private fun oats(): RecognizerResult {
        return RecognizerResult.Foods(
            combinedName = "Oats and milk",
            rows = listOf(
                RecognizedFood(
                    name = "Oats",
                    caloriesPer100g = 100f,
                    proteinPer100g = 17f,
                    fatPer100g = 7f,
                    carbsPer100g = 66f,
                    grams = 40f,
                ),
            ),
        )
    }
}

private class ClosedFoodRecognizer : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult = closed()

    override suspend fun scan(photo: ByteArray): RecognizerResult = closed()

    private fun closed(): RecognizerResult {
        return RecognizerResult.Failed(code = RecognizerError.Transport)
    }
}

private fun Context.cameraActivity(): Activity {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) {
            return current
        }
        current = current.baseContext
    }
    error("Camera needs an activity")
}
