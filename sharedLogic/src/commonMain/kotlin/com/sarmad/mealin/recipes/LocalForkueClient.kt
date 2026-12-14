package com.sarmad.mealin.recipes

// Forkue: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// Device tests use this client. It does not call Forkue.

import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.delay

private const val cardDelayMillis = 3_000L

private const val localIndexJson =
    """{"recipes":[{"id":"15-minute-garlic-shrimp-linguine","name":"Garlic Shrimp Linguine","total":25,"thumb":"https://example.test/shrimp.webp"},{"id":"oat-bowl","name":"Oat bowl","total":15}]}"""

private const val localCardJson =
    """{"id":"15-minute-garlic-shrimp-linguine","name":"Garlic Shrimp Linguine","url":"https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/","minutes":{"total":25},"diet":["pescatarian","nut-free"],"ingredients":["12 oz linguine, dried","1 lb shrimp"],"nutrition":{"calories":550},"image":{"url":"https://example.test/shrimp-card.webp"},"instructions":["Boil","Toss"],"license":"CC-BY-4.0"}"""

fun localForkueClient(): HttpClient {
    return mealHttpClient(
        MockEngine { request ->
            val path = request.url.encodedPath
            val closed = request.url.host != "example.test" || path.contains("recipe.php")
            if (closed) {
                respond(
                    content = "",
                    status = HttpStatusCode.InternalServerError,
                    headers = jsonHeaders(),
                )
            } else if (path == "/open/v1/index.json") {
                respond(
                    content = localIndexJson,
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            } else if (path == "/open/v1/recipes/15-minute-garlic-shrimp-linguine.json") {
                delay(cardDelayMillis)
                respond(
                    content = localCardJson,
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            } else {
                respond(
                    content = "",
                    status = HttpStatusCode.InternalServerError,
                    headers = jsonHeaders(),
                )
            }
        },
    )
}

private fun jsonHeaders() = headersOf(
    HttpHeaders.ContentType,
    ContentType.Application.Json.toString(),
)
