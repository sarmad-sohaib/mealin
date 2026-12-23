package com.sarmad.mealin.foodlog

// Search: docs/decisions/2026-12-02-food-search-and-meal-rows.md
// Timing: docs/decisions/2026-12-23-catalog-search-pages-the-match.md
// Tests: docs/decisions/2026-11-27-test-strategy.md

import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.CatalogDatabase
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

internal const val bananaFirstPageBudgetMs = 3_253L

internal val bananaFirstPageIds = listOf(
    568L,
    15713L,
    25002L,
    25971L,
    46119L,
    46697L,
    69733L,
    71882L,
    72787L,
    73920L,
)

fun assertBananaFirstPageStaysInsideBudget(driver: SqlDriver) {
    val search = SqlDelightFoodSearch(CatalogDatabase(driver))
    search.search(
        query = "banana",
        offset = 0,
        limit = 10,
    )
    val started = TimeSource.Monotonic.markNow()
    val hits = search.search(
        query = "banana",
        offset = 0,
        limit = 10,
    )
    val elapsedMs = started.elapsedNow().inWholeMilliseconds
    assertEquals(
        bananaFirstPageIds,
        hits.map { hit -> hit.id },
    )
    assertTrue(
        elapsedMs <= bananaFirstPageBudgetMs,
        "banana first page took ${elapsedMs}ms, budget is ${bananaFirstPageBudgetMs}ms",
    )
}
