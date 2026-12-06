package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-06-barcode-catalog-then-network.md
// Recorded bodies: sharedLogic/src/commonTest/resources/barcode/
// The quotes below are those files. commonTest does not open them.
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// Error codes: docs/decisions/2026-11-27-strings-stay-in-the-apps.md

import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.customfood.SqlDelightCustomFoodRepository
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.foodlog.FixedClock
import com.sarmad.mealin.foodlog.insertThreeFoodFixture
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.firstCustomFoodId
import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

private const val catalogCode = "000000000002"

private const val networkCode = "012345678905"

private const val missCode = "000000000000"

private const val recordedAt = 1_700_000_000_000L

private const val barcodeHitJson =
    """{"code":"012345678905","status":1,"product":{"product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","image_url":"https://example.test/oat.jpg","product_quantity":"250","product_quantity_unit":"g","serving_quantity":"100","serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}}"""

private const val barcodeMissJson =
    """{"code":"000000000000","status":0,"status_verbose":"product not found"}"""

private const val barcodeMalformedJson = """{"""

class BarcodeResolverTest {

    @Test
    fun catalogHitCountsZeroEngineRequests() = runTest {
        val opened = openBarcode(
            responseBody = barcodeHitJson,
            catalogUpc = catalogCode,
        )
        val code = BarcodeScanner { catalogCode }.scan()

        val result = opened.resolver.resolve(code)

        assertEquals(0, opened.engine.requestHistory.size)
        assertEquals(catalogBanana(), result)
        opened.close()
    }

    @Test
    fun hitStoresANetworkFoodAtOrAbove100001() = runTest {
        val opened = openBarcode(responseBody = barcodeHitJson)
        val code = BarcodeScanner { networkCode }.scan()

        val result = opened.resolver.resolve(code)
        val stored = result as? BarcodeResolution.Stored ?: error("expected a stored food")
        val again = opened.resolver.resolve(code)

        assertEquals(1, opened.engine.requestHistory.size)
        assertEquals("example.test", opened.engine.requestHistory.single().url.host)
        assertEquals(
            "/api/v2/product/$networkCode.json",
            opened.engine.requestHistory.single().url.encodedPath,
        )
        assertEquals(HttpMethod.Get, opened.engine.requestHistory.single().method)
        assertEquals(100_001L, stored.food.id)
        assertEquals(true, stored.food.id >= firstCustomFoodId)
        assertEquals(1L, stored.food.userId)
        assertEquals("Oat milk", stored.food.name)
        assertNull(stored.food.imageId)
        assertEquals("Oats Co", stored.food.brand)
        assertEquals(45f, stored.food.calories)
        assertEquals(1f, stored.food.protein)
        assertEquals(6.5f, stored.food.carbs)
        assertEquals(1.5f, stored.food.fat)
        assertEquals("Drinks", stored.food.category)
        assertEquals(networkCode, stored.food.upcCode)
        assertEquals(recordedAt, stored.food.createdAt)
        assertEquals(recordedAt, stored.food.updatedAt)
        assertEquals(stored.food, (again as? BarcodeResolution.Stored)?.food)
        val serving = opened.store.servings(foodId = stored.food.id).single()
        assertEquals("G", serving.unitName)
        assertEquals("G", serving.unitNamePlural)
        assertEquals(250f, serving.quantity)
        assertEquals(1f, serving.gramWeight)
        assertEquals("G", serving.abbreviation)
        val nutrients = opened.store.nutrients(foodId = stored.food.id) ?: error("nutrients are missing")
        assertEquals(45f, nutrients.macros.calories)
        assertEquals(1f, nutrients.macros.protein)
        assertEquals(6.5f, nutrients.macros.carbs)
        assertEquals(1.5f, nutrients.macros.fat)
        assertEquals(0.5f, nutrients.macros.fiber)
        assertEquals(120f, nutrients.minerals.calcium)
        assertEquals(0.25f, nutrients.minerals.iron)
        assertEquals(10f, nutrients.minerals.magnesium)
        assertEquals(40f, nutrients.minerals.potassium)
        assertEquals(0.5f, nutrients.minerals.zinc)
        assertEquals(1f, nutrients.vitamins.vitaminA)
        assertEquals(0.5f, nutrients.vitamins.vitaminB6)
        assertEquals(2f, nutrients.vitamins.vitaminC)
        assertEquals(0.25f, nutrients.vitamins.vitaminD)
        assertEquals(0.5f, nutrients.vitamins.vitaminE)
        assertEquals(0.25f, nutrients.vitamins.vitaminK)
        assertEquals(0.25f, nutrients.fattyAcids.omega3)
        assertEquals(0.5f, nutrients.fattyAcids.omega6)
        assertEquals(0.5f, nutrients.fattyAcids.saturatedFats)
        assertEquals(0.5475f, nutrients.fattyAcids.monounsaturatedFats)
        // (1.5 - 0.5 - 0.25) * 0.27, the legacy fatty-acid split.
        assertEquals(0.20250002f, nutrients.fattyAcids.polyunsaturatedFats)
        assertEquals(89.0, opened.catalog.foodQueries.foodById(id = 2L).executeAsOne())
        assertNull(opened.catalog.foodQueries.foodById(id = 100_001L).executeAsOneOrNull())
        opened.close()
    }

    @Test
    fun missIsBarcodeNotFound() = runTest {
        val opened = openBarcode(responseBody = barcodeMissJson)
        val code = BarcodeScanner { missCode }.scan()

        val result = opened.resolver.resolve(code)

        assertEquals(1, opened.engine.requestHistory.size)
        assertEquals(
            "/api/v2/product/$missCode.json",
            opened.engine.requestHistory.single().url.encodedPath,
        )
        assertEquals(
            BarcodeResolution.Failed(code = BarcodeFailure.BarcodeNotFound),
            result,
        )
        assertEquals(false, result.toString().contains("product not found"))
        assertNull(opened.store.food(id = 100_001L))
        opened.close()
    }

    @Test
    fun malformedJsonIsUnreadable() = runTest {
        val opened = openBarcode(responseBody = barcodeMalformedJson)
        val code = BarcodeScanner { networkCode }.scan()

        val result = opened.resolver.resolve(code)

        assertEquals(1, opened.engine.requestHistory.size)
        assertEquals(
            BarcodeResolution.Failed(code = BarcodeFailure.Unreadable),
            result,
        )
        assertNull(opened.store.food(id = 100_001L))
        opened.close()
    }
}

private fun catalogBanana(): BarcodeResolution {
    return BarcodeResolution.CatalogHit(
        id = 2L,
        name = "Banana, Medium, 7\" - 7 7/8\" Long",
        calories = 89f,
        protein = 1.09f,
        carbs = 22.84f,
        fat = 0.33f,
    )
}

private class OpenedBarcode(
    val catalog: CatalogDatabase,
    val store: CustomFoodStore,
    val engine: MockEngine,
    val resolver: BarcodeResolver,
    private val closeBoth: () -> Unit,
) {
    fun close() = closeBoth()
}

private fun openBarcode(
    responseBody: String,
    catalogUpc: String? = null,
): OpenedBarcode {
    val catalogDriver = inMemorySqlDriver()
    val userDriver = inMemorySqlDriver()
    CatalogDatabase.Schema.create(catalogDriver)
    UserDatabase.Schema.create(userDriver)
    insertThreeFoodFixture(catalogDriver)
    if (catalogUpc != null) {
        setUpc(
            driver = catalogDriver,
            id = 2L,
            code = catalogUpc,
        )
    }
    val engine = MockEngine {
        respond(
            content = responseBody,
            status = HttpStatusCode.OK,
            headers = jsonHeaders(),
        )
    }
    val store = CustomFoodStore(
        foods = SqlDelightCustomFoodRepository(
            user = UserDatabase(userDriver),
        ),
        ids = IncrementingIdGenerator(firstCustomFoodId),
        clock = FixedClock(Instant.fromEpochMilliseconds(recordedAt)),
    )
    return OpenedBarcode(
        catalog = CatalogDatabase(catalogDriver),
        store = store,
        engine = engine,
        resolver = BarcodeResolver(
            catalog = catalogDriver,
            user = userDriver,
            foods = store,
            userId = 1L,
            baseUrl = "https://example.test",
            http = mealHttpClient(engine),
        ),
        closeBoth = {
            catalogDriver.close()
            userDriver.close()
        },
    )
}

private fun setUpc(
    driver: SqlDriver,
    id: Long,
    code: String,
) {
    driver.execute(
        identifier = null,
        sql = "UPDATE Food SET upcCode = ? WHERE id = ?",
        parameters = 2,
        binders = {
            bindString(0, code)
            bindLong(1, id)
        },
    )
}

private fun jsonHeaders() = headersOf(
    HttpHeaders.ContentType,
    ContentType.Application.Json.toString(),
)
