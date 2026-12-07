package com.sarmad.mealin.start

import android.os.Handler
import android.os.Looper
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

// Splash and the Part 1 title: docs/decisions/2026-12-07-first-launch-is-a-start-store.md
// The beat is real time, off the UI dispatcher, so a Compose test clock does not skip it.
// It starts once the main thread can draw. A cold start does not spend the beat first.

internal suspend fun delayAfterTheScreenIsUp(millis: Long) {
    withContext(Dispatchers.Default) {
        val main = Handler(Looper.getMainLooper())
        var steadyPosts = 0
        val giveUpAt = System.nanoTime() + 15_000_000_000L
        while (steadyPosts < 2 && System.nanoTime() < giveUpAt) {
            val postedAt = System.nanoTime()
            suspendCancellableCoroutine { continuation ->
                val callback = Runnable {
                    if (continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
                main.post(callback)
                continuation.invokeOnCancellation {
                    main.removeCallbacks(callback)
                }
            }
            val waited = System.nanoTime() - postedAt
            steadyPosts = if (waited < 200_000_000L) steadyPosts + 1 else 0
        }
        delay(millis)
    }
}
