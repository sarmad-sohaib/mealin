package com.sarmad.mealin.recipes

// List path: docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md
// Recorded bodies: sharedLogic/src/commonTest/resources/recipes/
// The quotes below are those files. commonTest does not open them.

import com.sarmad.mealin.seam.SeamError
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
import kotlinx.coroutines.test.runTest

private const val recipeListJson =
    """{"status_code":true,"message":"listed","response":{"total_rows":1,"page":1,"results_per_page":10,"rows":[{"id":42,"title":"Oat bowl","time":15,"calories":320.5,"image_url":"https://example.test/oat.jpg"}]}}"""

private const val recipeFiltersJson =
    """{"status_code":true,"message":"listed","response":{"categories":["Breakfast","Soup"],"dietTypes":["Vegetarian","Vegan"],"countries":{"IT":"Italy","PK":"Pakistan"},"timeRange":[0,1470],"caloriesRange":[0,9999]}}"""

private const val recipeDetailJson =
    """{"status_code":true,"message":"listed","response":{"id":42,"title":"Oat bowl","category":"Breakfast","time":15,"procedures":["Boil","Stir"],"notes":["Serve warm"],"dietType":["Vegetarian"],"ingredients":["Oats","Milk"],"serving_size":"1 bowl","servings_per_recipe":"2","calories":320,"calories_from_fat":40,"total_fat":6,"saturated_fat":1,"cholesterol":5,"sodium":80,"total_carbohydrates":54,"dietary_fiber":8,"sugars":12,"protein":14,"vitamin_a":2,"vitamin_c":0,"calcium":110,"iron":3,"countries":["Pakistan"],"difficulty":1,"image_url":"https://example.test/oat.jpg"}}"""

class RecipeStoreTest {

    @Test
    fun listSendsTheFilteredPageQueryAndDecodesTheFixture() = runTest {
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/recipes_filter_paginated", request.url.encodedPath)
            assertEquals("oat", request.url.parameters["query"])
            assertEquals(
                listOf("Pakistan", "Italy"),
                request.url.parameters.getAll("country"),
            )
            assertEquals(
                listOf("Vegetarian", "Vegan"),
                request.url.parameters.getAll("dietType"),
            )
            assertEquals(listOf("Breakfast"), request.url.parameters.getAll("category"))
            assertEquals("2", request.url.parameters["page"])
            assertEquals("10", request.url.parameters["results_per_page"])
            assertEquals("100", request.url.parameters["calories_min"])
            assertEquals("500", request.url.parameters["calories_max"])
            assertEquals("5", request.url.parameters["time_min"])
            assertEquals("30", request.url.parameters["time_max"])
            respond(
                content = recipeListJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(
            RecipeIntent.LoadList(
                query = RecipeQuery(
                    query = "oat",
                    categories = listOf("Breakfast"),
                    countries = listOf("Pakistan:PK", "Italy"),
                    dietTypes = listOf("Vegetarian", "Vegan"),
                    caloriesMin = 100,
                    caloriesMax = 500,
                    timeMin = 5,
                    timeMax = 30,
                    page = 2,
                    resultsPerPage = 10,
                ),
            ),
        )

        assertEquals(oatPage(), store.state.value.list)
        assertNull(store.state.value.error)
    }

    @Test
    fun listSendsTimeMaxOnlyBelow1470() = runTest {
        val sent = mutableListOf<String?>()
        val engine = MockEngine { request ->
            assertEquals("/recipes_filter_paginated", request.url.encodedPath)
            sent += request.url.parameters["time_max"]
            respond(
                content = recipeListJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadList(query = RecipeQuery(timeMax = 1469)))
        store.apply(RecipeIntent.LoadList(query = RecipeQuery(timeMax = 1470)))

        assertEquals(listOf("1469", null), sent)
        assertEquals("Oat bowl", store.state.value.list?.recipes?.single()?.title)
        assertNull(store.state.value.error)
    }

    @Test
    fun filtersDecodeTheFixtureChoices() = runTest {
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/recipe_filters", request.url.encodedPath)
            assertEquals(true, request.url.parameters.isEmpty())
            respond(
                content = recipeFiltersJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadFilters)

        assertEquals(
            RecipeFilters(
                categories = listOf("Breakfast", "Soup"),
                dietTypes = listOf("Vegetarian", "Vegan"),
                countries = mapOf(
                    "IT" to "Italy",
                    "PK" to "Pakistan",
                ),
                timeRange = listOf(0, 1470),
                caloriesRange = listOf(0, 9999),
            ),
            store.state.value.filters,
        )
        assertNull(store.state.value.error)
    }

    @Test
    fun detailDecodesTheFixtureFields() = runTest {
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/recipes/42", request.url.encodedPath)
            assertEquals(true, request.url.parameters.isEmpty())
            respond(
                content = recipeDetailJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadDetail(id = 42))

        assertEquals(oatDetail(), store.state.value.detail)
        assertNull(store.state.value.error)
    }

    @Test
    fun transportFailureIsASeamErrorCode() = runTest {
        val engine = MockEngine {
            respond(
                content = "",
                status = HttpStatusCode.InternalServerError,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadList(query = RecipeQuery()))

        assertEquals(SeamError.Transport, store.state.value.error)
        assertNull(store.state.value.list)
    }

    @Test
    fun unreadableBodyIsASeamErrorCode() = runTest {
        val engine = MockEngine {
            respond(
                content = "not-json",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadDetail(id = 42))

        assertEquals(SeamError.Unreadable, store.state.value.error)
        assertNull(store.state.value.detail)
    }
}

private fun recipeStore(engine: MockEngine): RecipeStore {
    return RecipeStore(
        baseUrl = "https://example.test",
        http = mealHttpClient(engine),
    )
}

private fun jsonHeaders() = headersOf(
    HttpHeaders.ContentType,
    ContentType.Application.Json.toString(),
)

private fun oatPage(): RecipePage {
    return RecipePage(
        totalRows = 1,
        page = 1,
        resultsPerPage = 10,
        recipes = listOf(
            RecipeSummary(
                id = 42,
                title = "Oat bowl",
                time = 15,
                calories = 320.5f,
                imageUrl = "https://example.test/oat.jpg",
            ),
        ),
    )
}

private fun oatDetail(): RecipeDetail {
    return RecipeDetail(
        id = 42,
        title = "Oat bowl",
        category = "Breakfast",
        time = 15,
        procedures = listOf("Boil", "Stir"),
        notes = listOf("Serve warm"),
        dietType = listOf("Vegetarian"),
        ingredients = listOf("Oats", "Milk"),
        servingSize = "1 bowl",
        servingsPerRecipe = "2",
        calories = 320,
        caloriesFromFat = 40,
        totalFat = 6,
        saturatedFat = 1,
        cholesterol = 5,
        sodium = 80,
        totalCarbohydrates = 54,
        dietaryFiber = 8,
        sugars = 12,
        protein = 14,
        vitaminA = 2,
        vitaminC = 0,
        calcium = 110,
        iron = 3,
        countries = listOf("Pakistan"),
        difficulty = 1,
        imageUrl = "https://example.test/oat.jpg",
    )
}
