package com.sarmad.mealin.recognizer

// Recognizer: docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// Error codes: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// No Remote Config: docs/decisions/2026-11-27-no-store-and-health-services.md

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

interface FoodRecognizer {
    suspend fun describe(prompt: String): RecognizerResult

    suspend fun scan(photo: ByteArray): RecognizerResult
}

data class RecognizedFood(
    val name: String,
    val caloriesPer100g: Float,
    val proteinPer100g: Float,
    val fatPer100g: Float,
    val carbsPer100g: Float,
    val grams: Float,
)

sealed interface RecognizerResult {
    data class Foods(
        val combinedName: String,
        val rows: List<RecognizedFood>,
    ) : RecognizerResult

    data class Failed(
        val code: RecognizerError,
    ) : RecognizerResult
}

sealed interface RecognizerError {
    data object NoFood : RecognizerError

    data object InvalidNutrition : RecognizerError

    data object Unreadable : RecognizerError

    data object Transport : RecognizerError
}

class HttpFoodRecognizer(
    private val baseUrl: String,
    private val http: HttpClient,
) : FoodRecognizer {
    override suspend fun describe(prompt: String): RecognizerResult {
        return postRecognized(
            body = TextContent(prompt, ContentType.Text.Plain),
        )
    }

    override suspend fun scan(photo: ByteArray): RecognizerResult {
        return postRecognized(
            body = ByteArrayContent(photo, ContentType.Image.JPEG),
        )
    }

    private suspend fun postRecognized(body: OutgoingContent): RecognizerResult {
        val response = try {
            http.post(recognizeUrl()) {
                setBody(body)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return RecognizerResult.Failed(code = RecognizerError.Transport)
        }
        if (response.status.value !in 200..299) {
            return RecognizerResult.Failed(code = RecognizerError.Transport)
        }
        val decoded = try {
            response.body<RecognizedBody>()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return RecognizerResult.Failed(code = RecognizerError.Unreadable)
        }
        return decoded.toResult()
    }

    private fun recognizeUrl(): String {
        return baseUrl.trimEnd('/') + "/recognize"
    }
}

private const val maxCaloriesPer100g = 900f

@Serializable
private data class RecognizedBody(
    @SerialName("combined_food_name") val combinedFoodName: String,
    val ingredients: List<IngredientBody> = emptyList(),
)

@Serializable
private data class IngredientBody(
    @SerialName("individual_food_ingredients") val name: String,
    @SerialName("calories_per_100g") val caloriesPer100g: Float,
    @SerialName("carbs_per_100g") val carbsPer100g: Float,
    @SerialName("fat_per_100g") val fatPer100g: Float,
    @SerialName("protein_per_100g") val proteinPer100g: Float,
    @SerialName("total_estimated_food_in_grams") val grams: Float,
)

private fun IngredientBody.isValid(): Boolean {
    return caloriesPer100g > 0f &&
        caloriesPer100g < maxCaloriesPer100g &&
        proteinPer100g >= 0f &&
        carbsPer100g >= 0f &&
        fatPer100g >= 0f
}

private fun RecognizedBody.toResult(): RecognizerResult {
    if (ingredients.isEmpty()) {
        return RecognizerResult.Failed(code = RecognizerError.NoFood)
    }
    val rows = ingredients
        .filter { ingredient -> ingredient.isValid() }
        .map { ingredient ->
            RecognizedFood(
                name = ingredient.name,
                caloriesPer100g = ingredient.caloriesPer100g,
                proteinPer100g = ingredient.proteinPer100g,
                fatPer100g = ingredient.fatPer100g,
                carbsPer100g = ingredient.carbsPer100g,
                grams = ingredient.grams,
            )
        }
    if (rows.isEmpty()) {
        return RecognizerResult.Failed(code = RecognizerError.InvalidNutrition)
    }
    return RecognizerResult.Foods(
        combinedName = combinedFoodName,
        rows = rows,
    )
}
