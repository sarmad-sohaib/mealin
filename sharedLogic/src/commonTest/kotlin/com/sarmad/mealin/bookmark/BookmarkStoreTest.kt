package com.sarmad.mealin.bookmark

// Bookmark rows: docs/decisions/2026-12-06-bookmark-rows-are-user-database-version-7.md
// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Detail: docs/decisions/2026-11-30-recipe-list-calls-filtered-page.md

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

private const val recipeDetailJson =
    """{"status_code":true,"message":"listed","response":{"id":42,"title":"Oat bowl","category":"Breakfast","time":15,"procedures":["Boil","Stir"],"notes":["Serve warm"],"dietType":["Vegetarian"],"ingredients":["Oats","Milk"],"serving_size":"1 bowl","servings_per_recipe":"2","calories":320,"calories_from_fat":40,"total_fat":6,"saturated_fat":1,"cholesterol":5,"sodium":80,"total_carbohydrates":54,"dietary_fiber":8,"sugars":12,"protein":14,"vitamin_a":2,"vitamin_c":0,"calcium":110,"iron":3,"countries":["Pakistan"],"difficulty":1,"image_url":"https://example.test/oat.jpg"}}"""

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
            assertEquals("/recipes/42", request.url.encodedPath)
            assertEquals(true, request.url.parameters.isEmpty())
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = 42,
                title = "Listed oats",
            )
            gate.pause()
            respond(
                content = recipeDetailJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)
        val collector = watch(
            store = opened.store,
            id = 42,
            seen = seen,
        )

        try {
            val bookmarking = launch {
                opened.store.apply(
                    BookmarkIntent.Bookmark(
                        id = 42,
                        title = "Listed oats",
                    ),
                )
            }
            gate.untilPaused()
            advanceUntilIdle()
            assertEquals(listOf("Listed oats"), seen.map { bookmark -> bookmark.title })
            gate.resume()
            bookmarking.join()
            advanceUntilIdle()

            assertEquals(listOf("Listed oats", "Oat bowl"), seen.map { bookmark -> bookmark.title })
            assertOatDetail(seen.last())
            assertOatDetail(opened.store.state.value.opened ?: error("opened bookmark is missing"))
            assertEquals(listOf(42), opened.store.state.value.bookmarks.map { bookmark -> bookmark.id })
            assertEquals(setOf(42), opened.store.state.value.bookmarkedIds)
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
            assertEquals("/recipes/42", request.url.encodedPath)
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = 42,
                title = null,
            )
            gate.pause()
            respond(
                content = recipeDetailJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)
        val collector = watch(
            store = opened.store,
            id = 42,
            seen = seen,
        )

        try {
            val bookmarking = launch {
                opened.store.apply(
                    BookmarkIntent.Bookmark(
                        id = 42,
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

            assertEquals(listOf(null, "Oat bowl"), seen.map { bookmark -> bookmark.title })
            assertOatDetail(seen.last())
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
            assertEquals("/recipes/42", request.url.encodedPath)
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = 42,
                title = "Oat bowl",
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
                    id = 42,
                    title = "Oat bowl",
                ),
            )

            val state = opened.store.state.value
            val row = state.bookmarks.single()
            assertStub(
                bookmark = row,
                id = 42,
                title = "Oat bowl",
            )
            assertEquals(SeamError.Transport, state.error)
            assertEquals(setOf(42), state.bookmarkedIds)
        } finally {
            opened.close()
        }
    }

    @Test
    fun detailForAnotherIdLeavesTheStub() = runTest {
        lateinit var opened: OpenedBookmarks
        val engine = MockEngine { request ->
            assertEquals("/recipes/7", request.url.encodedPath)
            val stub = opened.store.state.value.opened ?: error("stub is missing")
            assertStub(
                bookmark = stub,
                id = 7,
                title = "Soup",
            )
            respond(
                content = recipeDetailJson,
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        opened = openBookmarks(engine)

        try {
            opened.store.apply(
                BookmarkIntent.Bookmark(
                    id = 7,
                    title = "Soup",
                ),
            )

            val state = opened.store.state.value
            val row = state.opened ?: error("opened bookmark is missing")
            assertStub(
                bookmark = row,
                id = 7,
                title = "Soup",
            )
            assertEquals(SeamError.Unreadable, state.error)
            assertEquals(setOf(7), state.bookmarkedIds)
        } finally {
            opened.close()
        }
    }

    @Test
    fun listOrdersBookmarksAndIdsMatchTheFlag() = runTest {
        val engine = MockEngine { request ->
            val id = request.url.encodedPath.substringAfterLast('/').toInt()
            assertEquals("/recipes/$id", request.url.encodedPath)
            respond(
                content = detailJson(
                    id = id,
                    title = "Recipe $id",
                ),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val opened = openBookmarks(engine)

        opened.store.apply(
            BookmarkIntent.Bookmark(
                id = 7,
                title = "Soup",
            ),
        )
        opened.store.apply(
            BookmarkIntent.Bookmark(
                id = 42,
                title = "Listed oats",
            ),
        )

        assertEquals(listOf(42, 7), opened.store.state.value.bookmarks.map { bookmark -> bookmark.id })
        assertEquals(
            listOf("Recipe 42", "Recipe 7"),
            opened.store.state.value.bookmarks.map { bookmark -> bookmark.title },
        )
        assertEquals(setOf(7, 42), opened.store.state.value.bookmarkedIds)
        assertNull(opened.store.state.value.error)
        opened.close()
    }

    @Test
    fun setBookmarkedTogglesTheFlagAndOpenStillReadsTheRow() = runTest {
        val opened = openBookmarks(oatEngine())

        opened.store.apply(
            BookmarkIntent.Bookmark(
                id = 42,
                title = "Listed oats",
            ),
        )
        opened.store.apply(
            BookmarkIntent.SetBookmarked(
                id = 42,
                isBookmarked = false,
            ),
        )

        assertEquals(emptyList(), opened.store.state.value.bookmarks)
        assertEquals(emptySet(), opened.store.state.value.bookmarkedIds)
        opened.store.apply(BookmarkIntent.Open(id = 42))
        val hidden = opened.store.state.value.opened ?: error("opened bookmark is missing")
        assertOatDetail(
            bookmark = hidden,
            isBookmarked = false,
        )

        opened.store.apply(
            BookmarkIntent.SetBookmarked(
                id = 42,
                isBookmarked = true,
            ),
        )

        assertEquals(listOf(42), opened.store.state.value.bookmarks.map { bookmark -> bookmark.id })
        assertEquals(setOf(42), opened.store.state.value.bookmarkedIds)
        assertOatDetail(opened.store.state.value.bookmarks.single())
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
        assertEquals(7L, UserDatabase.Schema.version)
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
    id: Int,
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

private fun oatEngine(): MockEngine {
    return MockEngine { request ->
        assertEquals("/recipes/42", request.url.encodedPath)
        respond(
            content = recipeDetailJson,
            status = HttpStatusCode.OK,
            headers = jsonHeaders(),
        )
    }
}

private fun detailJson(
    id: Int,
    title: String,
): String {
    return recipeDetailJson
        .replace(
            oldValue = "\"id\":42",
            newValue = "\"id\":$id",
        )
        .replace(
            oldValue = "\"title\":\"Oat bowl\"",
            newValue = "\"title\":\"$title\"",
        )
}

private fun jsonHeaders() = headersOf(
    HttpHeaders.ContentType,
    ContentType.Application.Json.toString(),
)

private fun assertStub(
    bookmark: Bookmark,
    id: Int,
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

private fun assertOatDetail(
    bookmark: Bookmark,
    isBookmarked: Boolean = true,
) {
    assertEquals(42, bookmark.id)
    assertEquals(isBookmarked, bookmark.isBookmarked)
    assertEquals("Oat bowl", bookmark.title)
    assertEquals("https://example.test/oat.jpg", bookmark.imageUrl)
    assertEquals("Breakfast", bookmark.category)
    assertEquals(15, bookmark.time)
    assertEquals(listOf("Boil", "Stir"), bookmark.procedures)
    assertEquals(listOf("Serve warm"), bookmark.notes)
    assertEquals(listOf("Vegetarian"), bookmark.dietType)
    assertEquals("1 bowl", bookmark.servingSize)
    assertEquals("2", bookmark.servingsPerRecipe)
    assertEquals(320, bookmark.calories)
    assertEquals(40, bookmark.caloriesFromFat)
    assertEquals(6, bookmark.totalFat)
    assertEquals(1, bookmark.saturatedFat)
    assertEquals(5, bookmark.cholesterol)
    assertEquals(80, bookmark.sodium)
    assertEquals(54, bookmark.totalCarbohydrates)
    assertEquals(8, bookmark.dietaryFiber)
    assertEquals(12, bookmark.sugars)
    assertEquals(14, bookmark.protein)
    assertEquals(2, bookmark.vitaminA)
    assertEquals(0, bookmark.vitaminC)
    assertEquals(110, bookmark.calcium)
    assertEquals(3, bookmark.iron)
    assertEquals(listOf("Oats", "Milk"), bookmark.ingredients)
    assertEquals(listOf("Pakistan"), bookmark.countries)
    assertNull(bookmark.categories)
    assertEquals(1, bookmark.difficulty)
    assertEquals(bookmarkInstant.toEpochMilliseconds(), bookmark.createdAt)
    assertEquals(bookmarkInstant.toEpochMilliseconds(), bookmark.updatedAt)
}

private class OpenedBookmarks(
    val store: BookmarkStore,
    private val driver: SqlDriver,
) {
    fun close() {
        driver.close()
    }
}
