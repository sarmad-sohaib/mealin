package com.sarmad.mealin.foodlog

// Name search: docs/decisions/2026-12-19-open-food-facts-name-search-is-separate.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// A null body refuses the call. The catalog search must not reach this client.

import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

fun openFoodFactsProbeClient(body: String?): HttpClient {
    val engine = MockEngine {
        if (body == null) {
            throw IllegalStateException("name search network is closed")
        }
        respond(
            content = body,
            status = HttpStatusCode.OK,
            headers = headersOf(
                HttpHeaders.ContentType,
                ContentType.Application.Json.toString(),
            ),
        )
    }
    return mealHttpClient(engine)
}
