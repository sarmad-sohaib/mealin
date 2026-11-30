package com.sarmad.mealin.seam

// Ktor and recorded JSON: docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md

import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable

// Recorded body: sharedLogic/src/commonTest/resources/seam/recorded.json
private const val recordedJson = """{"label":"recorded","count":1}"""

class PlatformSeamTest {

    @Test
    fun mockEngineDecodesTheRecordedJsonBody() = runTest {
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/recorded", request.url.encodedPath)
            respond(
                content = recordedJson,
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.ContentType,
                    ContentType.Application.Json.toString(),
                ),
            )
        }
        val client = mealHttpClient(engine)
        val decoded = client
            .get("https://example.test/recorded")
            .body<RecordedSample>()
        assertEquals(
            RecordedSample(label = "recorded", count = 1),
            decoded,
        )
    }

    @Test
    fun fixedClockReturnsTheInstantItWasGiven() {
        val instant = Instant.parse("2026-11-30T00:00:00Z")
        val clock = FixedClock(instant)
        assertEquals(instant, clock.now())
        assertEquals(instant, clock.now())
    }
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}

@Serializable
private data class RecordedSample(
    val label: String,
    val count: Int,
)
