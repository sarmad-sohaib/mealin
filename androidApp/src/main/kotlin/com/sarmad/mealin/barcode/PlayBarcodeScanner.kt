package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Play services owns the camera. This app does not request a camera permission.

import android.app.Activity
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class PlayBarcodeScanner(
    private val activity: Activity,
) : BarcodeScanner {
    override suspend fun scan(): String = suspendCancellableCoroutine { continuation ->
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .enableAutoZoom()
            .build()
        val task = GmsBarcodeScanning.getClient(activity, options).startScan()
        task.addOnSuccessListener { barcode ->
            if (continuation.isActive) {
                continuation.resume(barcode.rawValue?.trim().orEmpty())
            }
        }
        task.addOnFailureListener {
            if (continuation.isActive) {
                continuation.resume("")
            }
        }
    }
}
