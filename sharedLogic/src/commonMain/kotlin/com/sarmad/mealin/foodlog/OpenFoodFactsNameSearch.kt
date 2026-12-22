package com.sarmad.mealin.foodlog

// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// Error codes: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Custom food ids: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md

import com.sarmad.mealin.customfood.CustomFood
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.customfood.CustomNutrientFattyAcids
import com.sarmad.mealin.customfood.CustomNutrientInput
import com.sarmad.mealin.customfood.CustomNutrientMacros
import com.sarmad.mealin.customfood.CustomNutrientMinerals
import com.sarmad.mealin.customfood.CustomNutrientVitamins
import com.sarmad.mealin.customfood.NewCustomFood
import com.sarmad.mealin.customfood.NewCustomServing
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

const val openFoodFactsUserAgent = "MealIn/1.0 (https://github.com/sarmad-sohaib/mealin)"

private const val monounsaturatedShare = 0.73f

private const val polyunsaturatedShare = 0.27f

private val nameSearchJson = Json {
    ignoreUnknownKeys = true
}

data class RemoteFoodHit(
    val code: String,
    val name: String,
)

sealed interface NameSearchFailure {
    data object NeedsConnection : NameSearchFailure

    data object Unreadable : NameSearchFailure
}

sealed interface NameSearchResult {
    data class Hits(
        val products: List<RemoteFoodProduct>,
    ) : NameSearchResult

    data class Failed(
        val code: NameSearchFailure,
    ) : NameSearchResult
}

data class RemoteFoodProduct(
    val code: String,
    val name: String,
    val brand: String?,
    val category: String?,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val fiber: Float,
    val saturatedFat: Float,
    val transFat: Float,
    val calcium: Float,
    val iron: Float,
    val magnesium: Float,
    val potassium: Float,
    val zinc: Float,
    val vitaminA: Float,
    val vitaminB6: Float,
    val vitaminC: Float,
    val vitaminD: Float,
    val vitaminE: Float,
    val vitaminK: Float,
    val omega3: Float,
    val omega6: Float,
    val productQuantity: Float?,
    val productQuantityUnit: String?,
    val servingQuantity: Float?,
    val servingQuantityUnit: String?,
) {
    fun hit(): RemoteFoodHit {
        return RemoteFoodHit(
            code = code,
            name = name,
        )
    }
}

interface OpenFoodFactsNameSearch {
    suspend fun search(query: String): NameSearchResult
}

object ClosedOpenFoodFactsNameSearch : OpenFoodFactsNameSearch {
    override suspend fun search(query: String): NameSearchResult {
        return NameSearchResult.Failed(code = NameSearchFailure.NeedsConnection)
    }
}

class HttpOpenFoodFactsNameSearch(
    private val baseUrl: String,
    private val http: HttpClient,
) : OpenFoodFactsNameSearch {
    override suspend fun search(query: String): NameSearchResult {
        val response = try {
            http.get(searchUrl(query)) {
                header(HttpHeaders.UserAgent, openFoodFactsUserAgent)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return NameSearchResult.Failed(code = NameSearchFailure.NeedsConnection)
        }
        if (response.status.value !in 200..299) {
            return NameSearchResult.Failed(code = NameSearchFailure.NeedsConnection)
        }
        val text = try {
            response.bodyAsText()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return NameSearchResult.Failed(code = NameSearchFailure.NeedsConnection)
        }
        val body = try {
            nameSearchJson.decodeFromString<SearchBody>(text)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return NameSearchResult.Failed(code = NameSearchFailure.Unreadable)
        }
        return NameSearchResult.Hits(
            products = body.products.mapNotNull { product -> product.toRemote() },
        )
    }

    private fun searchUrl(query: String): String {
        val builder = URLBuilder(baseUrl.trimEnd('/'))
        builder.appendPathSegments("cgi", "search.pl")
        builder.parameters.append("search_terms", query)
        builder.parameters.append("json", "1")
        builder.parameters.append("page_size", "10")
        return builder.buildString()
    }
}

fun storeRemoteProduct(
    foods: CustomFoodStore,
    userId: Long,
    product: RemoteFoodProduct,
): CustomFood {
    val created = foods.create(
        NewCustomFood(
            userId = userId,
            name = product.name,
            imageId = null,
            brand = product.brand,
            calories = product.calories,
            protein = product.protein,
            carbs = product.carbs,
            fat = product.fat,
            category = product.category,
            upcCode = product.code,
        ),
    )
    val unit = product.productQuantityUnit?.uppercase() ?: "G"
    foods.saveServing(
        NewCustomServing(
            foodId = created.id,
            unitName = unit,
            unitNamePlural = product.productQuantityUnit?.uppercase()
                ?: product.servingQuantityUnit?.uppercase()
                ?: "G",
            quantity = product.productQuantity ?: product.servingQuantity,
            gramWeight = 1f,
            abbreviation = unit,
        ),
    )
    val remainder = product.fat.minus(product.saturatedFat + product.transFat)
    foods.saveNutrients(
        foodId = created.id,
        details = CustomNutrientInput(
            macros = CustomNutrientMacros(
                calories = product.calories,
                protein = product.protein,
                carbs = product.carbs,
                fat = product.fat,
                fiber = product.fiber,
            ),
            minerals = CustomNutrientMinerals(
                calcium = product.calcium,
                iron = product.iron,
                magnesium = product.magnesium,
                potassium = product.potassium,
                zinc = product.zinc,
            ),
            vitamins = CustomNutrientVitamins(
                vitaminA = product.vitaminA,
                vitaminB6 = product.vitaminB6,
                vitaminC = product.vitaminC,
                vitaminD = product.vitaminD,
                vitaminE = product.vitaminE,
                vitaminK = product.vitaminK,
            ),
            fattyAcids = CustomNutrientFattyAcids(
                omega3 = product.omega3,
                omega6 = product.omega6,
                saturatedFats = product.saturatedFat,
                monounsaturatedFats = remainder.times(monounsaturatedShare),
                polyunsaturatedFats = remainder.times(polyunsaturatedShare),
            ),
        ),
    )
    return created
}

@Serializable
private data class SearchBody(
    val products: List<SearchProductBody> = emptyList(),
)

@Serializable
private data class SearchProductBody(
    val code: String? = null,
    @SerialName("product_name") val productName: String? = null,
    val brands: String? = null,
    val categories: String? = null,
    @SerialName("product_quantity") val productQuantity: JsonElement? = null,
    @SerialName("product_quantity_unit") val productQuantityUnit: String? = null,
    @SerialName("serving_quantity") val servingQuantity: JsonElement? = null,
    @SerialName("serving_quantity_unit") val servingQuantityUnit: String? = null,
    val nutriments: SearchNutrimentBody = SearchNutrimentBody(),
) {
    fun toRemote(): RemoteFoodProduct? {
        val name = productName?.trim().orEmpty()
        val productCode = code?.trim().orEmpty()
        if (name.isEmpty() || productCode.isEmpty()) {
            return null
        }
        return RemoteFoodProduct(
            code = productCode,
            name = name,
            brand = brands,
            category = categories,
            calories = nutriments.energyKcal.toFloat(),
            protein = nutriments.proteins.toFloat(),
            carbs = nutriments.carbohydrates.toFloat(),
            fat = nutriments.fat.toFloat(),
            fiber = nutriments.fiber.toFloat(),
            saturatedFat = nutriments.saturatedFat.toFloat(),
            transFat = nutriments.transFat.toFloat(),
            calcium = nutriments.calcium.toFloat(),
            iron = nutriments.iron.toFloat(),
            magnesium = nutriments.magnesium.toFloat(),
            potassium = nutriments.potassium.toFloat(),
            zinc = nutriments.zinc.toFloat(),
            vitaminA = nutriments.vitaminA.toFloat(),
            vitaminB6 = nutriments.vitaminB6.toFloat(),
            vitaminC = nutriments.vitaminC.toFloat(),
            vitaminD = nutriments.vitaminD.toFloat(),
            vitaminE = nutriments.vitaminE.toFloat(),
            vitaminK = nutriments.vitaminK.toFloat(),
            omega3 = nutriments.omega3.toFloat(),
            omega6 = nutriments.omega6.toFloat(),
            productQuantity = productQuantity.asFloat(),
            productQuantityUnit = productQuantityUnit,
            servingQuantity = servingQuantity.asFloat(),
            servingQuantityUnit = servingQuantityUnit,
        )
    }
}

@Serializable
private data class SearchNutrimentBody(
    @SerialName("energy-kcal") val energyKcal: Double = 0.0,
    val proteins: Double = 0.0,
    val carbohydrates: Double = 0.0,
    val fat: Double = 0.0,
    val fiber: Double = 0.0,
    @SerialName("saturated-fat") val saturatedFat: Double = 0.0,
    @SerialName("trans-fat") val transFat: Double = 0.0,
    val calcium: Double = 0.0,
    val iron: Double = 0.0,
    val magnesium: Double = 0.0,
    val potassium: Double = 0.0,
    val zinc: Double = 0.0,
    @SerialName("vitamin-a") val vitaminA: Double = 0.0,
    @SerialName("vitamin-b6") val vitaminB6: Double = 0.0,
    @SerialName("vitamin-c") val vitaminC: Double = 0.0,
    @SerialName("vitamin-d") val vitaminD: Double = 0.0,
    @SerialName("vitamin-e") val vitaminE: Double = 0.0,
    @SerialName("vitamin-k") val vitaminK: Double = 0.0,
    @SerialName("omega-3") val omega3: Double = 0.0,
    @SerialName("omega-6") val omega6: Double = 0.0,
)

private fun JsonElement?.asFloat(): Float? {
    val primitive = this as? JsonPrimitive ?: return null
    primitive.doubleOrNull?.let { value ->
        return value.toFloat()
    }
    return primitive.content.toFloatOrNull()
}
