package com.sarmad.mealin.seam

// Error codes: docs/decisions/2026-11-27-strings-stay-in-the-apps.md

sealed interface SeamError {
    data object Transport : SeamError

    data object Unreadable : SeamError
}

sealed interface RemoteBody<out T> {
    data class Decoded<T>(
        val value: T,
    ) : RemoteBody<T>

    data class Failed(
        val code: SeamError,
    ) : RemoteBody<Nothing>
}
