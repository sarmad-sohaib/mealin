package com.sarmad.mealin.catalog

// Catalog copy: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md
// expect/actual: docs/decisions/2026-11-27-expect-actual-catalog-copy.md

import app.cash.sqldelight.db.SqlDriver

data class InstalledCatalog(
    val driver: SqlDriver,
    val checksum: String,
    val copied: Boolean,
    val path: String,
)

expect fun openReadOnlyCatalog(storageDirectory: String): InstalledCatalog

internal fun installCatalog(
    bundledBytes: ByteArray,
    bundledChecksum: String,
    existingBytes: ByteArray?,
    write: (ByteArray) -> Unit,
): Boolean {
    val expected = bundledChecksum.trim().lowercase()
    require(expected.length == 64 && expected.all { it in '0'..'9' || it in 'a'..'f' }) {
        "Bundled checksum is not a SHA-256 hex digest"
    }
    if (existingBytes != null && sha256Hex(existingBytes) == expected) {
        return false
    }
    val bundledHash = sha256Hex(bundledBytes)
    check(bundledHash == expected) {
        "Bundled catalog checksum is $bundledHash, checksum file is $expected"
    }
    write(bundledBytes)
    return true
}

internal fun normalizeCatalogChecksum(checksum: String): String {
    return checksum.trim().lowercase()
}
