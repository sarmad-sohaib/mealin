package com.sarmad.mealin.camera

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// The name is the recognizer result. This test does not parse JSON.

import com.sarmad.mealin.recognizer.FoodRecognizer
import com.sarmad.mealin.recognizer.RecognizedFood
import com.sarmad.mealin.recognizer.RecognizerResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class CameraStoreTest {

    @Test
    fun describeAndScanPutTheRecognizerNameOnTheState() = runTest {
        val store = CameraStore(recognizer = FixedRecognizer())

        store.apply(CameraIntent.Describe(prompt = "oats and milk"))

        assertEquals("oats and milk", store.state.value.prompt)
        assertFoodName(store.state.value.result)

        store.apply(CameraIntent.Scan(photo = byteArrayOf(1, 2, 3)))

        assertEquals(listOf(1, 2, 3), store.state.value.photo.map { byte -> byte.toInt() })
        assertFoodName(store.state.value.result)
    }
}

private fun assertFoodName(result: RecognizerResult?) {
    val foods = assertIs<RecognizerResult.Foods>(result)
    assertEquals("Oats and milk", foods.combinedName)
}

private class FixedRecognizer : FoodRecognizer {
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
