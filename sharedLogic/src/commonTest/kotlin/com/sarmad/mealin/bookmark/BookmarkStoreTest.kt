package com.sarmad.mealin.bookmark

// Bookmark rows: docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md
// Forkue ids: docs/decisions/2026-12-14-forkue-is-the-recipe-source.md
// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.foodlog.FixedClock
import com.sarmad.mealin.foodlog.tableNames
import com.sarmad.mealin.recipes.RecipeStore
import com.sarmad.mealin.seam.SeamError
import com.sarmad.mealin.seam.mealHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

private const val shrimpId = "15-minute-garlic-shrimp-linguine"

private const val recipeCardJson =
    """{"id":"15-minute-garlic-shrimp-linguine","name":"Garlic Shrimp Linguine","url":"https://forkue.com/recipe/15-minute-garlic-shrimp-linguine/","minutes":{"total":25},"diet":["pescatarian","nut-free"],"ingredients":["12 oz linguine, dried","1 lb shrimp"],"nutrition":{"calories":550},"image":{"url":"https://example.test/shrimp.webp"},"instructions":["Boil","Toss"]}"""

private val bookmarkInstant = Instant.parse("2026-12-06T12:00:00Z")

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarkStoreTest {

    @Test
    fun collectorSeesTheStubBeforeDetailReplacesIt() = runTest {
        val seen = mutableListOf<Bookmark>()
        lateinit var opened: OpenedBookmarks
        val gate = ResponseGate()
        val engine = MockEngine { request ->
            assertEquals("example.test", request.url.host)
            assertEquals("/open/v1/recipes/$shrimpId.json", request.url.encodedPath)
            assertEquals(true, request.url.parameters.isEmpty())
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = shrimpId,
                title = "Listed shrimp",
            )
            gate.pause()
            respond(
                content = recipeCardJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)
        val collector = watch(
            store = opened.store,
            id = shrimpId,
            seen = seen,
        )

        try {
            val bookmarking = launch {
                opened.store.apply(
                    BookmarkIntent.Bookmark(
                        id = shrimpId,
                        title = "Listed shrimp",
                    ),
                )
            }
            gate.untilPaused()
            advanceUntilIdle()
            assertEquals(listOf("Listed shrimp"), seen.map { bookmark -> bookmark.title })
            gate.resume()
            bookmarking.join()
            advanceUntilIdle()

            assertEquals(
                listOf("Listed shrimp", "Garlic Shrimp Linguine"),
                seen.map { bookmark -> bookmark.title },
            )
            assertShrimpDetail(seen.last())
            assertShrimpDetail(opened.store.state.value.opened ?: error("opened bookmark is missing"))
            assertEquals(listOf(shrimpId), opened.store.state.value.bookmarks.map { bookmark -> bookmark.id })
            assertEquals(setOf(shrimpId), opened.store.state.value.bookmarkedIds)
            assertNull(opened.store.state.value.error)
        } finally {
            collector.cancel()
            opened.close()
        }
    }

    @Test
    fun stubTitleIsNullWhenTheListHadNone() = runTest {
        val seen = mutableListOf<Bookmark>()
        lateinit var opened: OpenedBookmarks
        val gate = ResponseGate()
        val engine = MockEngine { request ->
            assertEquals("/open/v1/recipes/$shrimpId.json", request.url.encodedPath)
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = shrimpId,
                title = null,
            )
            gate.pause()
            respond(
                content = recipeCardJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)
        val collector = watch(
            store = opened.store,
            id = shrimpId,
            seen = seen,
        )

        try {
            val bookmarking = launch {
                opened.store.apply(
                    BookmarkIntent.Bookmark(
                        id = shrimpId,
                        title = null,
                    ),
                )
            }
            gate.untilPaused()
            advanceUntilIdle()
            assertEquals(listOf(null), seen.map { bookmark -> bookmark.title })
            gate.resume()
            bookmarking.join()
            advanceUntilIdle()

            assertEquals(
                listOf(null, "Garlic Shrimp Linguine"),
                seen.map { bookmark -> bookmark.title },
            )
            assertShrimpDetail(seen.last())
            assertNull(opened.store.state.value.error)
        } finally {
            collector.cancel()
            opened.close()
        }
    }

    @Test
    fun failedDetailLeavesTheStubAndAnErrorCode() = runTest {
        lateinit var opened: OpenedBookmarks
        val engine = MockEngine { request ->
            assertEquals("/open/v1/recipes/$shrimpId.json", request.url.encodedPath)
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = shrimpId,
                title = "Garlic Shrimp Linguine",
            )
            respond(
                content = "",
                status = HttpStatusCode.InternalServerError,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)

        try {
            opened.store.apply(
                BookmarkIntent.Bookmark(
                    id = shrimpId,
                    title = "Garlic Shrimp Linguine",
                ),
            )

            val state = opened.store.state.value
            val row = state.bookmarks.single()
            assertStub(
                bookmark = row,
                id = shrimpId,
                title = "Garlic Shrimp Linguine",
            )
            assertEquals(SeamError.Transport, state.error)
            assertEquals(setOf(shrimpId), state.bookmarkedIds)
        } finally {
            opened.close()
        }
    }

    @Test
    fun detailForAnotherIdLeavesTheStub() = runTest {
        lateinit var opened: OpenedBookmarks
        val engine = MockEngine { request ->
            assertEquals("/open/v1/recipes/soup.json", request.url.encodedPath)
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = "soup",
                title = "Soup",
            )
            respond(
                content = recipeCardJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)

        try {
            opened.store.apply(
                BookmarkIntent.Bookmark(
                    id = "soup",
                    title = "Soup",
                ),
            )

            val state = opened.store.state.value
            val row = state.opened ?: error("opened bookmark is missing")
            assertStub(
                bookmark = row,
                id = "soup",
                title = "Soup",
            )
            assertEquals(SeamError.Unreadable, state.error)
            assertEquals(setOf("soup"), state.bookmarkedIds)
        } finally {
            opened.close()
        }
    }

    @Test
    fun listOrdersBookmarksAndIdsMatchTheFlag() = runTest {
        val engine = MockEngine { request ->
            val id = request.url.encodedPath.substringAfterLast('/').removeSuffix(".json")
            assertEquals("/open/v1/recipes/$id.json", request.url.encodedPath)
            val title = if (id == "recipe-b") "Bowl" else "Soup"
            respond(
                content = detailJson(
                    id = id,
                    title = title,
                ),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val opened = openBookmarks(engine)

        opened.store.apply(
            BookmarkIntent.Bookmark(
                id = "recipe-a",
                title = "Soup",
            ),
        )
        opened.store.apply(
            BookmarkIntent.Bookmark(
                id = "recipe-b",
                title = "Bowl",
            ),
        )

        assertEquals(
            listOf("recipe-b", "recipe-a"),
            opened.store.state.value.bookmarks.map { bookmark -> bookmark.id },
        )
        assertEquals(
            listOf("Bowl", "Soup"),
            opened.store.state.value.bookmarks.map { bookmark -> bookmark.title },
        )
        assertEquals(setOf("recipe-a", "recipe-b"), opened.store.state.value.bookmarkedIds)
        assertNull(opened.store.state.value.error)
        opened.close()
    }

    @Test
    fun setBookmarkedTogglesTheFlagAndOpenStillReadsTheRow() = runTest {
        val opened = openBookmarks(shrimpEngine())

        opened.store.apply(
            BookmarkIntent.Bookmark(
                id = shrimpId,
                title = "Listed shrimp",
            ),
        )
        opened.store.apply(
            BookmarkIntent.SetBookmarked(
                id = shrimpId,
                isBookmarked = false,
            ),
        )

        assertEquals(emptyList(), opened.store.state.value.bookmarks)
        assertEquals(emptySet(), opened.store.state.value.bookmarkedIds)
        opened.store.apply(BookmarkIntent.Open(id = shrimpId))
        val hidden = opened.store.state.value.opened ?: error("opened bookmark is missing")
        assertShrimpDetail(
            bookmark = hidden,
            isBookmarked = false,
        )

        opened.store.apply(
            BookmarkIntent.SetBookmarked(
                id = shrimpId,
                isBookmarked = true,
            ),
        )

        assertEquals(listOf(shrimpId), opened.store.state.value.bookmarks.map { bookmark -> bookmark.id })
        assertEquals(setOf(shrimpId), opened.store.state.value.bookmarkedIds)
        assertShrimpDetail(opened.store.state.value.bookmarks.single())
        opened.close()
    }

    @Test
    fun migrationFromTheCustomFoodVersionCreatesTheBookmarkTable() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 0,
            newVersion = 1,
        )
        assertTrue("Bookmark" !in tableNames(driver))

        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 1,
            newVersion = 6,
        )
        assertTrue("Bookmark" !in tableNames(driver))

        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 6,
            newVersion = 7,
        )
        val names = tableNames(driver)

        assertTrue("Bookmark" in names)
        assertEquals(8L, UserDatabase.Schema.version)
        driver.close()
    }

    @Test
    fun migrationFromVersion7StoresTheForkueTextId() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 0,
            newVersion = 7,
        )
        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO Bookmark(id, isBookmarked, title, createdAt, updatedAt)
                VALUES (42, 1, 'Listed oats', 1, 1)
            """.trimIndent(),
            parameters = 0,
        )
        UserDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 7,
            newVersion = 8,
        )

        val row = UserDatabase(driver).bookmarkQueries.bookmarkById(id = "42").executeAsOne()
        assertEquals("42", row.id)
        assertEquals("Listed oats", row.title)
        assertEquals("TEXT", columnType(driver = driver, table = "Bookmark", column = "id"))
        assertEquals(8L, UserDatabase.Schema.version)
        driver.close()
    }
}

private class ResponseGate {
    private val entered = CompletableDeferred<Unit>()
    private val release = CompletableDeferred<Unit>()

    suspend fun pause() {
        entered.complete(Unit)
        release.await()
    }

    suspend fun untilPaused() {
        entered.await()
    }

    fun resume() {
        release.complete(Unit)
    }
}

private fun TestScope.watch(
    store: BookmarkStore,
    id: String,
    seen: MutableList<Bookmark>,
): Job {
    return launch {
        store.state.collect { state ->
            val row = state.opened?.takeIf { bookmark -> bookmark.id == id } ?: return@collect
            if (seen.lastOrNull() != row) {
                seen += row
            }
        }
    }
}

private fun openBookmarks(
    engine: MockEngine,
    clock: Clock = FixedClock(bookmarkInstant),
): OpenedBookmarks {
    val driver = inMemorySqlDriver()
    UserDatabase.Schema.create(driver)
    val store = BookmarkStore(
        bookmarks = SqlDelightBookmarkRepository(
            user = UserDatabase(driver),
        ),
        recipes = RecipeStore(
            baseUrl = "https://example.test",
            http = mealHttpClient(engine),
        ),
        clock = clock,
    )
    return OpenedBookmarks(
        store = store,
        driver = driver,
    )
}

private fun shrimpEngine(): MockEngine {
    return MockEngine { request ->
        assertEquals("/open/v1/recipes/$shrimpId.json", request.url.encodedPath)
        respond(
            content = recipeCardJson,
            status = HttpStatusCode.OK,
            headers = jsonHeaders(),
        )
    }
}

private fun detailJson(
    id: String,
    title: String,
): String {
    return """{"id":"$id","name":"$title","url":"https://example.test/$id","minutes":{"total":25},"diet":["pescatarian"],"ingredients":["12 oz linguine, dried"],"nutrition":{"calories":550},"image":{"url":"https://example.test/shrimp.webp"}}"""
}

private fun jsonHeaders() = headersOf(
    HttpHeaders.ContentType,
    ContentType.Application.Json.toString(),
)

private fun assertStub(
    bookmark: Bookmark,
    id: String,
    title: String?,
) {
    assertEquals(id, bookmark.id)
    assertEquals(true, bookmark.isBookmarked)
    assertEquals(title, bookmark.title)
    assertNull(bookmark.imageUrl)
    assertNull(bookmark.category)
    assertNull(bookmark.time)
    assertEquals(emptyList(), bookmark.procedures)
    assertEquals(emptyList(), bookmark.notes)
    assertEquals(emptyList(), bookmark.dietType)
    assertNull(bookmark.servingSize)
    assertNull(bookmark.servingsPerRecipe)
    assertNull(bookmark.calories)
    assertNull(bookmark.caloriesFromFat)
    assertNull(bookmark.totalFat)
    assertNull(bookmark.saturatedFat)
    assertNull(bookmark.cholesterol)
    assertNull(bookmark.sodium)
    assertNull(bookmark.totalCarbohydrates)
    assertNull(bookmark.dietaryFiber)
    assertNull(bookmark.sugars)
    assertNull(bookmark.protein)
    assertNull(bookmark.vitaminA)
    assertNull(bookmark.vitaminC)
    assertNull(bookmark.calcium)
    assertNull(bookmark.iron)
    assertEquals(emptyList(), bookmark.ingredients)
    assertEquals(emptyList(), bookmark.countries)
    assertNull(bookmark.categories)
    assertNull(bookmark.difficulty)
    assertEquals(bookmarkInstant.toEpochMilliseconds(), bookmark.createdAt)
    assertEquals(bookmarkInstant.toEpochMilliseconds(), bookmark.updatedAt)
}

private fun assertShrimpDetail(
    bookmark: Bookmark,
    isBookmarked: Boolean = true,
) {
    assertEquals(shrimpId, bookmark.id)
    assertEquals(isBookmarked, bookmark.isBookmarked)
    assertEquals("Garlic Shrimp Linguine", bookmark.title)
    assertEquals("https://example.test/shrimp.webp", bookmark.imageUrl)
    assertNull(bookmark.category)
    assertEquals(25, bookmark.time)
    assertEquals(emptyList(), bookmark.procedures)
    assertEquals(emptyList(), bookmark.notes)
    assertEquals(listOf("pescatarian", "nut-free"), bookmark.dietType)
    assertNull(bookmark.servingSize)
    assertNull(bookmark.servingsPerRecipe)
    assertEquals(550, bookmark.calories)
    assertNull(bookmark.caloriesFromFat)
    assertNull(bookmark.totalFat)
    assertNull(bookmark.saturatedFat)
    assertNull(bookmark.cholesterol)
    assertNull(bookmark.sodium)
    assertNull(bookmark.totalCarbohydrates)
    assertNull(bookmark.dietaryFiber)
    assertNull(bookmark.sugars)
    assertNull(bookmark.protein)
    assertNull(bookmark.vitaminA)
    assertNull(bookmark.vitaminC)
    assertNull(bookmark.calcium)
    assertNull(bookmark.iron)
    assertEquals(listOf("12 oz linguine, dried", "1 lb shrimp"), bookmark.ingredients)
    assertEquals(emptyList(), bookmark.countries)
    assertNull(bookmark.categories)
    assertNull(bookmark.difficulty)
    assertEquals(bookmarkInstant.toEpochMilliseconds(), bookmark.createdAt)
    assertEquals(bookmarkInstant.toEpochMilliseconds(), bookmark.updatedAt)
}

private fun columnType(
    driver: SqlDriver,
    table: String,
    column: String,
): String {
    return driver.executeQuery(
        identifier = null,
        sql = "SELECT type FROM pragma_table_info('$table') WHERE name = ?",
        mapper = { cursor ->
            check(cursor.next().value)
            QueryResult.Value(checkNotNull(cursor.getString(0)))
        },
        parameters = 1,
        binders = {
            bindString(0, column)
        },
    ).value
}

private class OpenedBookmarks(
    val store: BookmarkStore,
    private val driver: SqlDriver,
) {
    fun close() {
        driver.close()
    }
}
