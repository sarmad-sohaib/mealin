package com.sarmad.mealin.recipes

// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// The quotes below are the index and the card. This test does not open a file.
// Cooking steps in the card are not part of the decoded recipe.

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

private const val shrimpId = "15-minute-garlic-shrimp-linguine"

private const val recipeIndexJson =
    """{"recipes":[{"id":"15-minute-garlic-shrimp-linguine","name":"Garlic Shrimp Linguine","total":25,"thumb":"https://example.test/shrimp.webp","url":"https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/"},{"id":"oat-bowl","name":"Oat bowl","total":15},{"id":"plain","name":"Plain","total":5,"thumb":"  "}]}"""

private const val recipeCardJson =
    """{"id":"15-minute-garlic-shrimp-linguine","name":"Garlic Shrimp Linguine","url":"https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/","minutes":{"total":25},"diet":["pescatarian","nut-free"],"ingredients":["12 oz linguine, dried","1 lb shrimp"],"nutrition":{"calories":550},"image":{"url":"https://example.test/shrimp-card.webp"},"instructions":["Boil","Toss"],"license":"CC-BY-4.0"}"""

class RecipeStoreTest {

    @Test
    fun listReadsTheForkueIndex() = runTest {
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/open/v1/index.json", request.url.encodedPath)
            assertEquals(true, request.url.parameters.isEmpty())
            assertEquals(false, request.url.toString().contains("recipe.php"))
            assertEquals(false, request.url.host.contains("quantumgrove"))
            respond(
                content = recipeIndexJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadList)

        assertEquals(forkueIndex(), store.state.value.recipes)
        assertNull(store.state.value.error)
    }

    @Test
    fun cardReadsCaloriesIngredientsAndDiet() = runTest {
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/open/v1/recipes/$shrimpId.json", request.url.encodedPath)
            assertEquals(true, request.url.parameters.isEmpty())
            assertEquals(false, request.url.toString().contains("recipe.php"))
            respond(
                content = recipeCardJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val store = recipeStore(engine)

        store.apply(RecipeIntent.LoadCard(id = shrimpId))

        assertEquals(shrimpCard(), store.state.value.card)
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

        store.apply(RecipeIntent.LoadList)

        assertEquals(SeamError.Transport, store.state.value.error)
        assertEquals(emptyList(), store.state.value.recipes)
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

        store.apply(RecipeIntent.LoadCard(id = shrimpId))

        assertEquals(SeamError.Unreadable, store.state.value.error)
        assertNull(store.state.value.card)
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

private fun forkueIndex(): List<RecipeSummary> {
    return listOf(
        RecipeSummary(
            id = shrimpId,
            title = "Garlic Shrimp Linguine",
            minutes = 25,
            imageUrl = "https://example.test/shrimp.webp",
        ),
        RecipeSummary(
            id = "oat-bowl",
            title = "Oat bowl",
            minutes = 15,
            imageUrl = null,
        ),
        RecipeSummary(
            id = "plain",
            title = "Plain",
            minutes = 5,
            imageUrl = null,
        ),
    )
}

private fun shrimpCard(): RecipeCard {
    return RecipeCard(
        id = shrimpId,
        title = "Garlic Shrimp Linguine",
        minutes = 25,
        calories = 550,
        ingredients = listOf("12 oz linguine, dried", "1 lb shrimp"),
        diet = listOf("pescatarian", "nut-free"),
        url = "https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/",
        imageUrl = "https://example.test/shrimp-card.webp",
    )
}
