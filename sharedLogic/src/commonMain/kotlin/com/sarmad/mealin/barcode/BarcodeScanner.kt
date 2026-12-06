package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-06-barcode-catalog-then-network.md
// The platform owns the camera. This interface returns the scanned string.

fun interface BarcodeScanner {
    suspend fun scan(): String
}
