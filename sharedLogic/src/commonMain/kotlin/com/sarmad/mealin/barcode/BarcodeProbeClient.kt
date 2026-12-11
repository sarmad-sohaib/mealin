package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md
// A null body refuses the call. The catalog hit must not reach this client.

import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

fun barcodeProbeClient(body: String?): HttpClient {
    val engine = MockEngine {
        if (body == null) {
            throw IllegalStateException("barcode network is closed")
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
