package com.sarmad.mealin.seam

// HTTP: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException

fun mealHttpClient(engine: HttpClientEngine): HttpClient {
    return HttpClient(engine) {
        install(ContentNegotiation) {
            json()
        }
    }
}

suspend inline fun <reified T> HttpClient.readJson(url: String): RemoteBody<T> {
    val response = try {
        get(url)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return RemoteBody.Failed(code = SeamError.Transport)
    }
    if (response.status.value !in 200..299) {
        try {
            response.bodyAsText()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return RemoteBody.Failed(code = SeamError.Transport)
        }
        return RemoteBody.Failed(code = SeamError.Transport)
    }
    return try {
        RemoteBody.Decoded(value = response.body())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        RemoteBody.Failed(code = SeamError.Unreadable)
    }
}
