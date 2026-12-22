package com.sarmad.mealin.foodlog

// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// Error codes: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// The recorded body is the quote below. This test does not call Open Food Facts.

import com.sarmad.mealin.barcode.SqlDelightStoredFoodLog
import com.sarmad.mealin.barcode.barcodeFoodIdStart
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.customfood.SqlDelightCustomFoodRepository
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.firstCustomFoodId
import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

private const val recordedAt = 1_700_000_000_000L

private const val oatMilkSearchJson =
    """{"count":1,"page":1,"page_size":10,"products":[{"code":"012345678905","product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","product_quantity":250,"product_quantity_unit":"g","serving_quantity":100,"serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}]}"""

class OpenFoodFactsNameSearchTest {

    @Test
    fun catalogSearchDoesNotCallOpenFoodFacts() = runTest {
        val opened = openNameSearch(responseBody = oatMilkSearchJson)

        opened.store.apply(
            FoodLogIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )

        assertEquals(0, opened.engine.requestHistory.size)
        assertEquals(
            listOf(
                "Banana chips",
                "Banana, Medium, 7\" - 7 7/8\" Long",
                "Smoothie, banana",
            ),
            opened.store.state.value.results.map { hit -> hit.name },
        )
        assertEquals(emptyList(), opened.store.state.value.remoteResults)
        opened.close()
    }

    @Test
    fun submittedNameReadsSearchTermsAndKeepsCatalogResults() = runTest {
        val opened = openNameSearch(responseBody = oatMilkSearchJson)
        opened.store.apply(
            FoodLogIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )
        val catalogNames = opened.store.state.value.results.map { hit -> hit.name }

        opened.store.apply(FoodLogIntent.SearchOpenFoodFacts(query = "oat milk"))

        val request = opened.engine.requestHistory.single()
        assertEquals(1, opened.engine.requestHistory.size)
        assertEquals("world.openfoodfacts.org", request.url.host)
        assertEquals("/cgi/search.pl", request.url.encodedPath)
        assertEquals("oat milk", request.url.parameters["search_terms"])
        assertEquals("1", request.url.parameters["json"])
        assertEquals("10", request.url.parameters["page_size"])
        assertEquals(openFoodFactsUserAgent, request.headers[HttpHeaders.UserAgent])
        assertEquals(catalogNames, opened.store.state.value.results.map { hit -> hit.name })
        assertEquals(listOf("Oat milk"), opened.store.state.value.remoteResults.map { hit -> hit.name })
        assertEquals("012345678905", opened.store.state.value.remoteResults.single().code)
        assertNull(opened.store.state.value.remoteFailure)
        opened.close()
    }

    @Test
    fun pickedProductIsACustomFoodAndStaysOutOfCatalogResults() = runTest {
        val opened = openNameSearch(responseBody = oatMilkSearchJson)
        opened.store.apply(FoodLogIntent.SearchOpenFoodFacts(query = "oat milk"))

        opened.store.apply(FoodLogIntent.PickRemote(code = "012345678905"))

        val shown = opened.store.state.value.shown ?: error("picked food was not shown")
        assertTrue(shown.id >= firstCustomFoodId)
        assertEquals("Oat milk", shown.name)
        opened.store.apply(
            FoodLogIntent.Search(
                query = "oat milk",
                offset = 0,
                limit = 10,
            ),
        )
        assertEquals(emptyList(), opened.store.state.value.results)
        assertEquals("Oat milk", opened.foods.food(shown.id)?.name)
        opened.close()
    }

    @Test
    fun loggedRemoteFoodKeepsTheStoredCalories() = runTest {
        val opened = openNameSearch(responseBody = oatMilkSearchJson)
        opened.store.apply(FoodLogIntent.SearchOpenFoodFacts(query = "oat milk"))
        opened.store.apply(FoodLogIntent.PickRemote(code = "012345678905"))
        val shown = opened.store.state.value.shown ?: error("picked food was not shown")

        opened.store.apply(
            FoodLogIntent.LogMeal(
                mealType = "breakfast",
                foodId = shown.id,
                servingId = shown.servingId,
                quantity = 1f,
            ),
        )

        assertEquals(45f, opened.store.state.value.logged?.calories)
        assertEquals(shown.id, opened.store.state.value.logged?.foodId)
        opened.close()
    }

    @Test
    fun offlineSearchLeavesCatalogResultsAndAsksForAConnection() = runTest {
        val opened = openNameSearch(responseBody = null)
        opened.store.apply(
            FoodLogIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )
        val catalogNames = opened.store.state.value.results.map { hit -> hit.name }

        opened.store.apply(FoodLogIntent.SearchOpenFoodFacts(query = "oat milk"))

        assertEquals(catalogNames, opened.store.state.value.results.map { hit -> hit.name })
        assertEquals(emptyList(), opened.store.state.value.remoteResults)
        assertEquals(NameSearchFailure.NeedsConnection, opened.store.state.value.remoteFailure)
        opened.close()
    }

    @Test
    fun blankNameSendsNoRequest() = runTest {
        val opened = openNameSearch(responseBody = oatMilkSearchJson)

        opened.store.apply(FoodLogIntent.SearchOpenFoodFacts(query = "   "))

        assertEquals(0, opened.engine.requestHistory.size)
        assertEquals(emptyList(), opened.store.state.value.remoteResults)
        opened.close()
    }
}

private class OpenedNameSearch(
    val store: FoodLogStore,
    val engine: MockEngine,
    val foods: CustomFoodStore,
    private val catalogDriver: app.cash.sqldelight.db.SqlDriver,
    private val userDriver: app.cash.sqldelight.db.SqlDriver,
) {
    fun close() {
        catalogDriver.close()
        userDriver.close()
    }
}

private fun openNameSearch(responseBody: String?): OpenedNameSearch {
    val catalogDriver = inMemorySqlDriver()
    val userDriver = inMemorySqlDriver()
    CatalogDatabase.Schema.create(catalogDriver)
    UserDatabase.Schema.create(userDriver)
    insertThreeFoodFixture(catalogDriver)
    val catalog = CatalogDatabase(catalogDriver)
    val user = UserDatabase(userDriver)
    val repository = SqlDelightCustomFoodRepository(user = user)
    val clock = FixedClock(Instant.fromEpochMilliseconds(recordedAt))
    val foods = CustomFoodStore(
        foods = repository,
        ids = IncrementingIdGenerator(start = barcodeFoodIdStart(foods = repository)),
        clock = clock,
    )
    val engine = MockEngine { request ->
        if (responseBody == null) {
            throw IllegalStateException("name search network is closed")
        }
        respond(
            content = responseBody,
            status = HttpStatusCode.OK,
            headers = headersOf(
                HttpHeaders.ContentType,
                ContentType.Application.Json.toString(),
            ),
        )
    }
    val store = FoodLogStore(
        search = SqlDelightFoodSearch(catalog),
        meals = SqlDelightMealLogRepository(
            catalog = catalog,
            user = user,
        ),
        clock = clock,
        nameSearch = HttpOpenFoodFactsNameSearch(
            baseUrl = openFoodFactsBaseUrl,
            http = mealHttpClient(engine),
            foods = foods,
            userId = 1L,
        ),
        storedLog = SqlDelightStoredFoodLog(user = user),
        customFoods = repository,
    )
    return OpenedNameSearch(
        store = store,
        engine = engine,
        foods = foods,
        catalogDriver = catalogDriver,
        userDriver = userDriver,
    )
}
