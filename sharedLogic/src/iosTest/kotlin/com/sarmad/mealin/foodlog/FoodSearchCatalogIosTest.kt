package com.sarmad.mealin.foodlog

// Real catalog: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md
// Timing: docs/decisions/2026-12-23-catalog-search-pages-the-match.md

import com.sarmad.mealin.catalog.openReadOnlyCatalog
import kotlin.test.Test
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

@OptIn(ExperimentalForeignApi::class)
class FoodSearchCatalogIosTest {

    @Test
    fun bananaReturnsFoodId2() {
        val directory = NSTemporaryDirectory() + "food-search-" + NSUUID().UUIDString
        val created = NSFileManager.defaultManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        check(created) { "Could not create $directory" }
        val installed = openReadOnlyCatalog(directory)
        try {
            assertBananaSearchReturnsFoodId2(installed.driver)
        } finally {
            installed.driver.close()
            NSFileManager.defaultManager.removeItemAtPath(
                path = directory,
                error = null,
            )
        }
    }

    @Test
    fun bananaFirstPageStaysInsideBudget() {
        val directory = NSTemporaryDirectory() + "food-search-timing-" + NSUUID().UUIDString
        val created = NSFileManager.defaultManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        check(created) { "Could not create $directory" }
        val installed = openReadOnlyCatalog(directory)
        try {
            assertBananaFirstPageStaysInsideBudget(installed.driver)
        } finally {
            installed.driver.close()
            NSFileManager.defaultManager.removeItemAtPath(
                path = directory,
                error = null,
            )
        }
    }
}
