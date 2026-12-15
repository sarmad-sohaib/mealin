package com.sarmad.mealin.seam

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay

fun iosHttpEngine(): HttpClientEngine = Darwin.create()

private const val oatDetailJson =
    """{"id":"42","name":"Oat bowl","url":"https://example.test/oat","minutes":{"total":15},"diet":["Vegetarian"],"ingredients":["Oats","Milk"],"nutrition":{"calories":320}}"""

fun localRecipeEngine(): HttpClientEngine = MockEngine {
    delay(1_500)
    respond(
        content = oatDetailJson,
        status = HttpStatusCode.OK,
        headers = headersOf(
            HttpHeaders.ContentType,
            ContentType.Application.Json.toString(),
        ),
    )
}

fun iosDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

fun iosIoDispatcher(): CoroutineDispatcher = Dispatchers.Default.limitedParallelism(parallelism = 64)

fun iosMainDispatcher(): CoroutineDispatcher = Dispatchers.Main
