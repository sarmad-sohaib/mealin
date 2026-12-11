package com.sarmad.mealin.camera

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Camera: docs/decisions/2026-12-11-add-opens-camera-and-describe.md
// The name is the recognizer result. The logged numbers are the snapshot.
// This test does not parse JSON.

import com.sarmad.mealin.barcode.StoredFoodLog
import com.sarmad.mealin.foodlog.LoggedFood
import com.sarmad.mealin.recognizer.FoodRecognizer
import com.sarmad.mealin.recognizer.RecognizedFood
import com.sarmad.mealin.recognizer.RecognizerError
import com.sarmad.mealin.recognizer.RecognizerResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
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

    @Test
    fun describeLogsTheScaledSnapshot() = runTest {
        val log = RecordingLog()
        val store = loggingStore(log = log, recognizer = FixedRecognizer())

        store.apply(CameraIntent.Describe(prompt = "  oats and milk  "))
        store.apply(CameraIntent.Log(mealType = " breakfast "))

        assertEquals("oats and milk", store.state.value.prompt)
        assertFoodName(store.state.value.result)
        assertEquals(1, log.calls)
        assertEquals("breakfast", log.mealType)
        assertEquals(recognizedFoodId, log.foodId)
        assertEquals(recognizedServingId, log.servingId)
        assertEquals(1f, log.quantity)
        assertEquals(scaled(perHundred = 100f, grams = 40f), log.calories)
        assertEquals(scaled(perHundred = 17f, grams = 40f), log.protein)
        assertEquals(scaled(perHundred = 7f, grams = 40f), log.fat)
        assertEquals(scaled(perHundred = 66f, grams = 40f), log.carbohydrates)
        assertEquals(11_122_026, log.date)
        val logged = store.state.value.logged
        assertEquals(log.calories, logged?.calories)
        assertEquals(9L, logged?.foodLogId)
    }

    @Test
    fun scanLogsTheSumOfTheRows() = runTest {
        val log = RecordingLog()
        val store = loggingStore(log = log, recognizer = TwoFoodRecognizer())

        store.apply(CameraIntent.Scan(photo = byteArrayOf(1, 2, 3)))
        store.apply(CameraIntent.Log(mealType = "lunch"))

        assertEquals(listOf(1, 2, 3), store.state.value.photo.map { byte -> byte.toInt() })
        assertEquals(1, log.calls)
        assertEquals("lunch", log.mealType)
        assertEquals(
            scaled(perHundred = 100f, grams = 40f) + scaled(perHundred = 200f, grams = 50f),
            log.calories,
        )
        assertEquals(
            scaled(perHundred = 17f, grams = 40f) + scaled(perHundred = 3f, grams = 50f),
            log.protein,
        )
        assertEquals(
            scaled(perHundred = 7f, grams = 40f) + scaled(perHundred = 4f, grams = 50f),
            log.fat,
        )
        assertEquals(
            scaled(perHundred = 66f, grams = 40f) + scaled(perHundred = 5f, grams = 50f),
            log.carbohydrates,
        )
    }

    @Test
    fun blankPromptFailedResultAndBlankMealDoNotLog() = runTest {
        val log = RecordingLog()
        val blank = loggingStore(log = log, recognizer = UnusedRecognizer())
        blank.apply(CameraIntent.Describe(prompt = "   "))
        blank.apply(CameraIntent.Log(mealType = "breakfast"))
        assertEquals("", blank.state.value.prompt)
        assertNull(blank.state.value.result)
        assertEquals(0, log.calls)

        val failed = loggingStore(log = log, recognizer = FailedRecognizer())
        failed.apply(CameraIntent.Describe(prompt = "oats"))
        failed.apply(CameraIntent.Log(mealType = "breakfast"))
        assertIs<RecognizerResult.Failed>(failed.state.value.result)
        assertEquals(0, log.calls)

        val store = loggingStore(log = log, recognizer = FixedRecognizer())
        store.apply(CameraIntent.Describe(prompt = "oats and milk"))
        store.apply(CameraIntent.Log(mealType = " "))
        assertFoodName(store.state.value.result)
        assertNull(store.state.value.logged)
        assertEquals(0, log.calls)
    }

    @Test
    fun logWithoutAWriterLeavesTheFoodName() = runTest {
        val store = CameraStore(recognizer = FixedRecognizer())

        store.apply(CameraIntent.Describe(prompt = "oats and milk"))
        store.apply(CameraIntent.Log(mealType = "breakfast"))

        assertFoodName(store.state.value.result)
        assertNull(store.state.value.logged)
    }
}

private fun loggingStore(
    log: RecordingLog,
    recognizer: FoodRecognizer,
): CameraStore {
    return CameraStore(
        recognizer = recognizer,
        storedLog = log,
        clock = FixedClock(Instant.parse("2026-12-11T12:00:00Z")),
    )
}

private fun assertFoodName(result: RecognizerResult?) {
    val foods = assertIs<RecognizerResult.Foods>(result)
    assertEquals("Oats and milk", foods.combinedName)
}

private fun scaled(
    perHundred: Float,
    grams: Float,
): Float = perHundred * (grams / 100f)

private fun oats(): RecognizedFood {
    return RecognizedFood(
        name = "Oats",
        caloriesPer100g = 100f,
        proteinPer100g = 17f,
        fatPer100g = 7f,
        carbsPer100g = 66f,
        grams = 40f,
    )
}

private class FixedRecognizer : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult = foods(listOf(oats()))

    override suspend fun scan(photo: ByteArray): RecognizerResult = foods(listOf(oats()))
}

private class TwoFoodRecognizer : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult = plate()

    override suspend fun scan(photo: ByteArray): RecognizerResult = plate()

    private fun plate(): RecognizerResult {
        return foods(
            listOf(
                oats(),
                RecognizedFood(
                    name = "Milk",
                    caloriesPer100g = 200f,
                    proteinPer100g = 3f,
                    fatPer100g = 4f,
                    carbsPer100g = 5f,
                    grams = 50f,
                ),
            ),
        )
    }
}

private class FailedRecognizer : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult {
        return RecognizerResult.Failed(code = RecognizerError.NoFood)
    }

    override suspend fun scan(photo: ByteArray): RecognizerResult {
        return RecognizerResult.Failed(code = RecognizerError.Transport)
    }
}

private class UnusedRecognizer : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult {
        error("describe was called")
    }

    override suspend fun scan(photo: ByteArray): RecognizerResult {
        error("scan was called")
    }
}

private fun foods(rows: List<RecognizedFood>): RecognizerResult {
    return RecognizerResult.Foods(
        combinedName = "Oats and milk",
        rows = rows,
    )
}

private class RecordingLog : StoredFoodLog {
    var calls = 0
    var mealType = ""
    var foodId = 0L
    var servingId = 0L
    var quantity = 0f
    var calories = 0f
    var protein = 0f
    var fat = 0f
    var carbohydrates = 0f
    var date = 0

    override fun log(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        calories: Float,
        protein: Float,
        fat: Float,
        carbohydrates: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood {
        calls += 1
        this.mealType = mealType
        this.foodId = foodId
        this.servingId = servingId
        this.quantity = quantity
        this.calories = calories
        this.protein = protein
        this.fat = fat
        this.carbohydrates = carbohydrates
        this.date = date
        return LoggedFood(
            mealId = 1L,
            foodLogId = 9L,
            foodId = foodId,
            servingId = servingId,
            quantity = quantity,
            calories = calories,
            protein = protein,
            fat = fat,
            carbohydrates = carbohydrates,
        )
    }
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
