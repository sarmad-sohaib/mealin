package com.sarmad.mealin.seam

// Composition root: docs/decisions/2026-11-27-constructor-injection.md
// Clock, ids, locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlin.time.Clock

class SharedGraph(
    val clock: Clock,
    val ids: IdGenerator,
    val locale: AppLocale,
    engine: HttpClientEngine,
    val defaultDispatcher: CoroutineDispatcher,
    val ioDispatcher: CoroutineDispatcher,
    val mainDispatcher: CoroutineDispatcher,
) {
    val http: HttpClient = mealHttpClient(engine)
}
