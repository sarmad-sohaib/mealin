package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-06-barcode-catalog-then-network.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// Error codes: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Custom food ids: docs/decisions/2026-12-06-custom-food-rows-are-user-database-version-6.md

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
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
import io.ktor.client.statement.bodyAsText
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val monounsaturatedShare = 0.73f

private const val polyunsaturatedShare = 0.27f

private val barcodeJson = Json {
    ignoreUnknownKeys = true
}

sealed interface BarcodeFailure {
    data object BarcodeNotFound : BarcodeFailure

    data object Unreadable : BarcodeFailure

    data object Transport : BarcodeFailure
}

sealed interface BarcodeResolution {
    data class CatalogHit(
        val id: Long,
        val name: String,
        val calories: Float,
        val protein: Float,
        val carbs: Float,
        val fat: Float,
    ) : BarcodeResolution

    data class Stored(
        val food: CustomFood,
    ) : BarcodeResolution

    data class Failed(
        val code: BarcodeFailure,
    ) : BarcodeResolution
}

class BarcodeResolver(
    private val catalog: SqlDriver,
    private val user: SqlDriver,
    private val foods: CustomFoodStore,
    private val userId: Long,
    private val baseUrl: String,
    private val http: HttpClient,
) {
    suspend fun resolve(code: String): BarcodeResolution {
        catalogHit(catalog, code)?.let { hit ->
            return hit
        }
        customFoodId(user, code)?.let { id ->
            foods.food(id)?.let { food ->
                return BarcodeResolution.Stored(food = food)
            }
        }
        return fetch(code)
    }

    private suspend fun fetch(code: String): BarcodeResolution {
        val response = try {
            http.get(productUrl(code))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return BarcodeResolution.Failed(code = BarcodeFailure.Transport)
        }
        if (response.status.value !in 200..299) {
            return BarcodeResolution.Failed(code = BarcodeFailure.BarcodeNotFound)
        }
        val text = try {
            response.bodyAsText()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return BarcodeResolution.Failed(code = BarcodeFailure.Transport)
        }
        val body = try {
            barcodeJson.decodeFromString<BarcodeBody>(text)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return BarcodeResolution.Failed(code = BarcodeFailure.Unreadable)
        }
        if (body.status != 1) {
            return BarcodeResolution.Failed(code = BarcodeFailure.BarcodeNotFound)
        }
        return store(code, body)
    }

    private fun productUrl(code: String): String {
        val builder = URLBuilder(baseUrl.trimEnd('/'))
        builder.appendPathSegments("api", "v2", "product", "$code.json")
        return builder.buildString()
    }

    private fun store(code: String, body: BarcodeBody): BarcodeResolution {
        val product = body.product
        val nutriments = product.nutriments
        val calories = nutriments.energyKcal.toFloat()
        val protein = nutriments.proteins.toFloat()
        val carbs = nutriments.carbohydrates.toFloat()
        val fat = nutriments.fat.toFloat()
        val created = foods.create(
            NewCustomFood(
                userId = userId,
                name = product.productName ?: "",
                imageId = null,
                brand = product.brands,
                calories = calories,
                protein = protein,
                carbs = carbs,
                fat = fat,
                category = product.categories,
                upcCode = body.code ?: code,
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
                quantity = product.productQuantity?.toFloat()
                    ?: product.servingQuantity?.toFloat(),
                gramWeight = 1f,
                abbreviation = unit,
            ),
        )
        val saturated = nutriments.saturatedFat.toFloat()
        val trans = nutriments.transFat.toFloat()
        val remainder = fat.minus(saturated + trans)
        foods.saveNutrients(
            foodId = created.id,
            details = CustomNutrientInput(
                macros = CustomNutrientMacros(
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    fiber = nutriments.fiber.toFloat(),
                ),
                minerals = CustomNutrientMinerals(
                    calcium = nutriments.calcium.toFloat(),
                    iron = nutriments.iron.toFloat(),
                    magnesium = nutriments.magnesium.toFloat(),
                    potassium = nutriments.potassium.toFloat(),
                    zinc = nutriments.zinc.toFloat(),
                ),
                vitamins = CustomNutrientVitamins(
                    vitaminA = nutriments.vitaminA.toFloat(),
                    vitaminB6 = nutriments.vitaminB6.toFloat(),
                    vitaminC = nutriments.vitaminC.toFloat(),
                    vitaminD = nutriments.vitaminD.toFloat(),
                    vitaminE = nutriments.vitaminE.toFloat(),
                    vitaminK = nutriments.vitaminK.toFloat(),
                ),
                fattyAcids = CustomNutrientFattyAcids(
                    omega3 = nutriments.omega3.toFloat(),
                    omega6 = nutriments.omega6.toFloat(),
                    saturatedFats = saturated,
                    monounsaturatedFats = remainder.times(monounsaturatedShare),
                    polyunsaturatedFats = remainder.times(polyunsaturatedShare),
                ),
            ),
        )
        return BarcodeResolution.Stored(food = created)
    }
}

private fun catalogHit(driver: SqlDriver, code: String): BarcodeResolution.CatalogHit? {
    return driver.executeQuery(
        identifier = null,
        sql = """
            SELECT id, name, calories, protein, carbs, fat
            FROM Food
            WHERE upcCode = ?
            LIMIT 1
        """.trimIndent(),
        mapper = { cursor ->
            if (!cursor.next().value) {
                QueryResult.Value(null)
            } else {
                QueryResult.Value(
                    BarcodeResolution.CatalogHit(
                        id = cursor.getLong(0) ?: error("catalog food id is missing"),
                        name = cursor.getString(1) ?: error("catalog food name is missing"),
                        calories = cursor.getDouble(2)?.toFloat()
                            ?: error("catalog calories are missing"),
                        protein = cursor.getDouble(3)?.toFloat()
                            ?: error("catalog protein is missing"),
                        carbs = cursor.getDouble(4)?.toFloat()
                            ?: error("catalog carbs are missing"),
                        fat = cursor.getDouble(5)?.toFloat()
                            ?: error("catalog fat is missing"),
                    ),
                )
            }
        },
        parameters = 1,
        binders = {
            bindString(0, code)
        },
    ).value
}

private fun customFoodId(driver: SqlDriver, code: String): Long? {
    return driver.executeQuery(
        identifier = null,
        sql = """
            SELECT id
            FROM CustomFood
            WHERE upcCode = ?
            LIMIT 1
        """.trimIndent(),
        mapper = { cursor ->
            if (!cursor.next().value) {
                QueryResult.Value(null)
            } else {
                QueryResult.Value(cursor.getLong(0))
            }
        },
        parameters = 1,
        binders = {
            bindString(0, code)
        },
    ).value
}

@Serializable
private data class BarcodeBody(
    val code: String? = null,
    val status: Int = 0,
    val product: ProductBody = ProductBody(),
)

@Serializable
private data class ProductBody(
    @SerialName("product_name") val productName: String? = null,
    val brands: String? = null,
    val categories: String? = null,
    @SerialName("product_quantity") val productQuantity: String? = null,
    @SerialName("product_quantity_unit") val productQuantityUnit: String? = null,
    @SerialName("serving_quantity") val servingQuantity: String? = null,
    @SerialName("serving_quantity_unit") val servingQuantityUnit: String? = null,
    val nutriments: NutrimentBody = NutrimentBody(),
)

@Serializable
private data class NutrimentBody(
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
