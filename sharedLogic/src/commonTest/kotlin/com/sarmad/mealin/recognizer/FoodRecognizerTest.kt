package com.sarmad.mealin.recognizer

// One recorded body: docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md
// Recorded body: sharedLogic/src/commonTest/resources/recognizer/recorded.json
// The quote below is that file. commonTest does not open it.
// DescribeFoodUseCase and GetAiFoodDetailsUseCase both return food rows.
// FoodScanner calls one generateContent model, checks input_type, then both
// parse this body. The file has no input_type, so a text prompt and a photo
// payload decode the same bytes. MealFoodLog has no source column, so the
// foods are returned and not stored.

import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

private const val recordedJson =
    """{"combined_food_name":"Oats and milk","ingredients":[{"individual_food_ingredients":"Oats","calories_per_100g":100.0,"carbs_per_100g":66.0,"fat_per_100g":7.0,"protein_per_100g":17.0,"total_estimated_food_in_grams":40.0}]}"""

class FoodRecognizerTest {

    @Test
    fun textAndPhotoDecodeTheSameRecordedBody() = runTest {
        val seen = mutableListOf<SeenRequest>()
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/recognize", request.url.encodedPath)
            assertEquals(HttpMethod.Post, request.method)
            val contentType = request.body.contentType
            seen += SeenRequest(
                type = contentType?.contentType,
                subtype = contentType?.contentSubtype,
                bytes = request.body.toByteArray().toList(),
            )
            respond(
                content = recordedJson,
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString(),
                ),
            )
        }
        val recognizer: FoodRecognizer = HttpFoodRecognizer(
            baseUrl = "https://example.test",
            http = mealHttpClient(engine),
        )

        val fromText = recognizer.describe(prompt = "oats and milk")
        val fromPhoto = recognizer.scan(photo = byteArrayOf(1, 2, 3))

        assertEquals(
            listOf(
                SeenRequest(
                    type = "text",
                    subtype = "plain",
                    bytes = "oats and milk".encodeToByteArray().toList(),
                ),
                SeenRequest(
                    type = "image",
                    subtype = "jpeg",
                    bytes = byteArrayOf(1, 2, 3).toList(),
                ),
            ),
            seen,
        )
        assertEquals(oats(), fromText)
        assertEquals(oats(), fromPhoto)
    }
}

private data class SeenRequest(
    val type: String?,
    val subtype: String?,
    val bytes: List<Byte>,
)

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
