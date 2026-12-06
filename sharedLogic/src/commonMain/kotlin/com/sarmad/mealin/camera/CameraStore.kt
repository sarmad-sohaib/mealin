package com.sarmad.mealin.camera

// Screen store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Recognizer: docs/decisions/2026-12-05-recognizer-posts-one-recorded-body.md
// Camera: docs/decisions/2026-12-07-camera-screen-collects-a-shared-store.md

import com.sarmad.mealin.recognizer.FoodRecognizer
import com.sarmad.mealin.recognizer.RecognizerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CameraState(
    val prompt: String = "",
    val photo: ByteArray = byteArrayOf(),
    val result: RecognizerResult? = null,
)

sealed interface CameraIntent {
    data class Describe(
        val prompt: String,
    ) : CameraIntent

    class Scan(
        val photo: ByteArray,
    ) : CameraIntent
}

class CameraStore(
    private val recognizer: FoodRecognizer,
) {
    private val stateFlow = MutableStateFlow(CameraState())
    val state: StateFlow<CameraState> = stateFlow.asStateFlow()

    suspend fun apply(intent: CameraIntent) {
        when (intent) {
            is CameraIntent.Describe -> describe(intent.prompt)
            is CameraIntent.Scan -> scan(intent.photo)
        }
    }

    private suspend fun describe(prompt: String) {
        val current = stateFlow.value
        stateFlow.value = CameraState(
            prompt = prompt,
            photo = current.photo,
            result = recognizer.describe(prompt = prompt),
        )
    }

    private suspend fun scan(photo: ByteArray) {
        val current = stateFlow.value
        stateFlow.value = CameraState(
            prompt = current.prompt,
            photo = photo,
            result = recognizer.scan(photo = photo),
        )
    }
}
