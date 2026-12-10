package com.sarmad.mealin.customfood

// Create: docs/decisions/2026-12-11-create-food-and-meal-from-add.md
// The stored numbers are the ones the person entered. This test does not scale them.

import com.sarmad.mealin.seam.firstCustomFoodId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class CreateFoodStoreTest {

    @Test
    fun saveStoresTheTypedFoodAndTheNextIdFollowsIt() = runTest {
        val clock = FixedClock(Instant.parse("2026-12-11T08:00:00Z"))
        val foods = FakeCustomFoods()
        val store = CreateFoodStore(
            foods = foods,
            clock = clock,
            userId = 1L,
        )

        store.apply(kitchenOats(name = " Kitchen oats "))

        val stored = foods.allFoods().single()
        val serving = foods.servings(stored.id).single()
        val macros = foods.savedNutrients(stored.id)?.macros ?: error("nutrients are missing")
        assertEquals(firstCustomFoodId, stored.id)
        assertEquals(1L, stored.userId)
        assertEquals("Kitchen oats", stored.name)
        assertNull(stored.imageId)
        assertNull(stored.brand)
        assertEquals(120f, stored.calories)
        assertEquals(4f, stored.protein)
        assertEquals(20f, stored.carbs)
        assertEquals(2f, stored.fat)
        assertNull(stored.category)
        assertNull(stored.upcCode)
        assertEquals(clock.now().toEpochMilliseconds(), stored.createdAt)
        assertEquals(stored.createdAt, stored.updatedAt)
        assertEquals("gram", serving.unitName)
        assertEquals("grams", serving.unitNamePlural)
        assertEquals(1f, serving.quantity)
        assertEquals(1f, serving.gramWeight)
        assertEquals("g", serving.abbreviation)
        assertEquals(120f, macros.calories)
        assertEquals(4f, macros.protein)
        assertEquals(20f, macros.carbs)
        assertEquals(2f, macros.fat)
        assertEquals("Kitchen oats", store.state.value.savedName)
        assertEquals(listOf("Kitchen oats"), store.state.value.myFoods)

        val again = CreateFoodStore(
            foods = foods,
            clock = clock,
            userId = 1L,
        )
        assertEquals("", again.state.value.savedName)
        assertEquals(listOf("Kitchen oats"), again.state.value.myFoods)
        again.apply(kitchenOats(name = "Evening oats"))
        assertEquals(firstCustomFoodId + 1L, foods.allFoods().last().id)
        assertEquals(listOf("Kitchen oats", "Evening oats"), again.state.value.myFoods)
    }

    @Test
    fun aBlankNameOrABadNumberDoesNotWrite() = runTest {
        val foods = FakeCustomFoods()
        val store = CreateFoodStore(
            foods = foods,
            clock = FixedClock(Instant.parse("2026-12-11T08:00:00Z")),
            userId = 1L,
        )

        store.apply(kitchenOats(name = " "))
        store.apply(kitchenOats().copy(calories = -1f))
        store.apply(kitchenOats().copy(protein = -1f))
        store.apply(kitchenOats().copy(carbs = -1f))
        store.apply(kitchenOats().copy(fat = -1f))
        store.apply(kitchenOats().copy(servingQuantity = 0f))

        assertTrue(foods.allFoods().isEmpty())
        assertEquals("", store.state.value.savedName)
        assertEquals(emptyList(), store.state.value.myFoods)
    }
}

private fun kitchenOats(name: String = "Kitchen oats"): CreateFoodIntent.Save {
    return CreateFoodIntent.Save(
        name = name,
        calories = 120f,
        protein = 4f,
        carbs = 20f,
        fat = 2f,
        servingQuantity = 1f,
    )
}

private class FakeCustomFoods : CustomFoodRepository {
    private val rows = linkedMapOf<Long, CustomFood>()
    private val servingRows = linkedMapOf<Long, MutableList<CustomServing>>()
    private val nutrientRows = linkedMapOf<Long, CustomNutrientInput>()
    private var nextServingId = 1L

    fun savedNutrients(foodId: Long): CustomNutrientInput? = nutrientRows[foodId]

    override fun insert(
        id: Long,
        food: NewCustomFood,
        createdAt: Long,
        updatedAt: Long,
    ) {
        rows[id] = CustomFood(
            id = id,
            userId = food.userId,
            name = food.name,
            imageId = food.imageId,
            brand = food.brand,
            calories = food.calories,
            protein = food.protein,
            carbs = food.carbs,
            fat = food.fat,
            category = food.category,
            upcCode = food.upcCode,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    override fun food(id: Long): CustomFood? = rows[id]

    override fun allFoods(): List<CustomFood> = rows.values.toList()

    override fun insertServing(serving: NewCustomServing): CustomServing {
        val stored = CustomServing(
            id = nextServingId,
            foodId = serving.foodId,
            unitName = serving.unitName,
            unitNamePlural = serving.unitNamePlural,
            quantity = serving.quantity,
            gramWeight = serving.gramWeight,
            abbreviation = serving.abbreviation,
        )
        nextServingId += 1
        servingRows.getOrPut(serving.foodId) { mutableListOf() }.add(stored)
        return stored
    }

    override fun servings(foodId: Long): List<CustomServing> {
        return servingRows[foodId].orEmpty()
    }

    override fun insertNutrients(
        foodId: Long,
        details: CustomNutrientInput,
        atEpochMillis: Long,
    ): Boolean {
        if (rows[foodId] == null) {
            return false
        }
        nutrientRows[foodId] = details
        return true
    }

    override fun nutrients(foodId: Long): CustomNutrientDetails? = null
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}
