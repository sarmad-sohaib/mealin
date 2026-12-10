package com.sarmad.mealin.customfood

// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// The meal keeps the catalog hit. This test does not scale its calories.

import com.sarmad.mealin.foodlog.FoodSearchHit
import com.sarmad.mealin.foodlog.FoodSearchRepository
import com.sarmad.mealin.nutrition.formatDateToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

class CreateMealStoreTest {

    @Test
    fun saveWritesASavedMealFromACatalogHit() = runTest {
        val instant = Instant.parse("2026-12-11T08:00:00Z")
        val search = FakeMealSearch()
        val meals = FakeCustomMeals()
        val store = CreateMealStore(
            search = search,
            meals = meals,
            clock = FixedClock(instant),
        )

        store.apply(
            CreateMealIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )
        assertEquals("Banana", store.state.value.results.first().name)
        store.apply(CreateMealIntent.AddFood(foodId = 9L))
        store.apply(CreateMealIntent.AddFood(foodId = 4L))
        assertTrue(store.state.value.foods.isEmpty())
        store.apply(CreateMealIntent.AddFood(foodId = 2L))
        store.apply(CreateMealIntent.AddFood(foodId = 2L))

        val draft = store.state.value.foods.single()
        assertEquals(2L, draft.foodId)
        assertEquals("Banana", draft.name)
        assertEquals(3L, draft.servingId)

        store.apply(
            CreateMealIntent.Save(
                name = " Tuesday bowl ",
                mealType = "lunch",
            ),
        )

        val saved = meals.inserted.single()
        val utcDate = instant.toLocalDateTime(TimeZone.UTC).date
        assertEquals("Tuesday bowl", saved.mealName)
        assertEquals("lunch", saved.mealType)
        assertEquals(0, saved.isScan)
        assertNull(saved.imageId)
        assertEquals(instant.toEpochMilliseconds(), saved.atEpochMillis)
        assertEquals(
            formatDateToInt(
                day = utcDate.day,
                month = utcDate.month.number,
                year = utcDate.year,
            ),
            saved.date,
        )
        val food = saved.foods.single()
        assertEquals(2L, food.foodId)
        assertEquals(3L, food.servingId)
        assertEquals(1f, food.quantity)
        assertEquals("Tuesday bowl", store.state.value.savedName)
        assertTrue(store.state.value.foods.isEmpty())
        assertTrue(store.state.value.results.isEmpty())
    }

    @Test
    fun aBlankNameOrAnEmptyDraftDoesNotWrite() = runTest {
        val meals = FakeCustomMeals()
        val store = CreateMealStore(
            search = FakeMealSearch(),
            meals = meals,
            clock = FixedClock(Instant.parse("2026-12-11T08:00:00Z")),
        )

        store.apply(
            CreateMealIntent.Save(
                name = "Tuesday bowl",
                mealType = "lunch",
            ),
        )
        store.apply(
            CreateMealIntent.Search(
                query = "banana",
                offset = 0,
                limit = 10,
            ),
        )
        store.apply(CreateMealIntent.AddFood(foodId = 2L))
        store.apply(
            CreateMealIntent.Save(
                name = " ",
                mealType = "lunch",
            ),
        )
        store.apply(
            CreateMealIntent.Save(
                name = "Tuesday bowl",
                mealType = " ",
            ),
        )

        assertTrue(meals.inserted.isEmpty())
        assertEquals("", store.state.value.savedName)
        assertEquals(2L, store.state.value.foods.single().foodId)
    }
}

private class FakeMealSearch : FoodSearchRepository {
    override fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit> {
        if (!query.contains("banana")) {
            return emptyList()
        }
        return listOf(
            FoodSearchHit(id = 2L, name = "Banana"),
            FoodSearchHit(id = 4L, name = "Banana split"),
        )
    }

    override fun firstServingId(foodId: Long): Long? {
        return when (foodId) {
            2L -> 3L
            else -> null
        }
    }
}

private class FakeCustomMeals : CustomMealRepository {
    val inserted = mutableListOf<InsertedMeal>()

    override fun insert(
        mealName: String,
        mealType: String,
        foods: List<CustomMealFoodDraft>,
        imageId: Long?,
        isScan: Int,
        atEpochMillis: Long,
        date: Int,
    ): Long {
        inserted += InsertedMeal(
            mealName = mealName,
            mealType = mealType,
            foods = foods,
            imageId = imageId,
            isScan = isScan,
            atEpochMillis = atEpochMillis,
            date = date,
        )
        return inserted.size.toLong()
    }

    override fun meal(id: Long): StoredCustomMeal? = null

    override fun meals(): List<StoredCustomMeal> = emptyList()

    override fun delete(id: Long): Boolean = false
}

private data class InsertedMeal(
    val mealName: String,
    val mealType: String,
    val foods: List<CustomMealFoodDraft>,
    val imageId: Long?,
    val isScan: Int,
    val atEpochMillis: Long,
    val date: Int,
)

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
