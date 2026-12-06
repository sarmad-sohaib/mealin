package com.sarmad.mealin.camera

import com.sarmad.mealin.recognizer.RecognizerResult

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
