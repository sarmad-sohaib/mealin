package com.sarmad.mealin.foodlog

// Real catalog: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md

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
}
