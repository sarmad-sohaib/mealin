package com.sarmad.mealin.barcode

// Barcode: docs/decisions/2026-12-11-add-scans-a-barcode.md
// Recorded bodies: sharedLogic/src/commonTest/resources/barcode/
// The quotes below are those files. commonTest does not open them.
// The logged calories are the repository result or the stored macros.

import com.sarmad.mealin.customfood.CustomFood
import com.sarmad.mealin.customfood.CustomFoodRepository
import com.sarmad.mealin.customfood.CustomFoodStore
import com.sarmad.mealin.customfood.CustomNutrientDetails
import com.sarmad.mealin.customfood.CustomNutrientInput
import com.sarmad.mealin.customfood.CustomServing
import com.sarmad.mealin.customfood.NewCustomFood
import com.sarmad.mealin.customfood.NewCustomServing
import com.sarmad.mealin.customfood.SqlDelightCustomFoodRepository
import com.sarmad.mealin.db.CatalogDatabase
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import com.sarmad.mealin.foodlog.FixedClock
import com.sarmad.mealin.foodlog.FoodSearchHit
import com.sarmad.mealin.foodlog.FoodSearchRepository
import com.sarmad.mealin.foodlog.LoggedFood
import com.sarmad.mealin.foodlog.MealLogRepository
import com.sarmad.mealin.foodlog.SqlDelightFoodSearch
import com.sarmad.mealin.foodlog.insertThreeFoodFixture
import com.sarmad.mealin.home.SqlDelightDayMeals
import com.sarmad.mealin.nutrition.formatDateToInt
import com.sarmad.mealin.seam.IncrementingIdGenerator
import com.sarmad.mealin.seam.firstCustomFoodId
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
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

private const val catalogCode = "000000000002"

private const val networkCode = "012345678905"

private const val recordedAt = 1_700_000_000_000L

private const val oatMilkBody =
    """{"code":"012345678905","status":1,"product":{"product_name":"Oat milk","brands":"Oats Co","categories":"Drinks","image_url":"https://example.test/oat.jpg","product_quantity":"250","product_quantity_unit":"g","serving_quantity":"100","serving_quantity_unit":"ml","nutriments":{"energy-kcal":45,"proteins":1.0,"carbohydrates":6.5,"fat":1.5,"fiber":0.5,"saturated-fat":0.5,"trans-fat":0.25,"calcium":120.0,"iron":0.25,"magnesium":10.0,"potassium":40.0,"zinc":0.5,"vitamin-a":1.0,"vitamin-b6":0.5,"vitamin-c":2.0,"vitamin-d":0.25,"vitamin-e":0.5,"vitamin-k":0.25,"omega-3":0.25,"omega-6":0.5}}}"""

class BarcodeStoreTest {

    @Test
    fun barcodeFoodIdStartStaysAtOrAbove100001() {
        assertEquals(firstCustomFoodId, barcodeFoodIdStart(existingIds = emptyList()))
        assertEquals(firstCustomFoodId, barcodeFoodIdStart(existingIds = listOf(50L)))
        assertEquals(100_002L, barcodeFoodIdStart(existingIds = listOf(firstCustomFoodId)))
        assertEquals(
            100_005L,
            barcodeFoodIdStart(existingIds = listOf(firstCustomFoodId, 100_004L)),
        )
    }

    @Test
    fun catalogHitOpensTheFoodAndDoesNotCallTheNetwork() = runTest {
        val opened = openStore(responseBody = oatMilkBody, catalogUpc = catalogCode)
        val meals = RecordingMeals()
        val stored = RecordingStoredLog()
        val store = opened.store(
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = meals,
            storedLog = stored,
        )

        store.apply(BarcodeIntent.Scan)

        assertEquals(0, opened.engine.requestHistory.size)
        assertEquals("Banana, Medium, 7\" - 7 7/8\" Long", store.state.value.name)
        assertEquals(2L, store.state.value.foodId)
        assertEquals(3L, store.state.value.servingId)
        assertNull(store.state.value.failure)
        assertNull(store.state.value.logged)
        opened.close()
    }

    @Test
    fun catalogLogPublishesTheRepositoryCalories() = runTest {
        val opened = openStore(responseBody = oatMilkBody, catalogUpc = catalogCode)
        val meals = RecordingMeals()
        val stored = RecordingStoredLog()
        val store = opened.store(
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = meals,
            storedLog = stored,
        )
        store.apply(BarcodeIntent.Scan)

        store.apply(BarcodeIntent.Log(mealType = "breakfast"))

        assertEquals(1, meals.calls)
        assertEquals(0, stored.calls)
        assertEquals("breakfast", meals.mealType)
        assertEquals(2L, meals.foodId)
        assertEquals(3L, meals.servingId)
        assertEquals(1f, meals.quantity)
        assertEquals(recordedAt, meals.atEpochMillis)
        assertEquals(utcDate(recordedAt), meals.date)
        assertEquals(105f, store.state.value.logged?.calories)
        assertEquals(2L, store.state.value.logged?.foodId)
        opened.close()
    }

    @Test
    fun blankCodeAndMissingServingLeaveTheState() = runTest {
        val opened = openStore(responseBody = oatMilkBody, catalogUpc = catalogCode)
        val store = opened.store(
            scanner = BarcodeScanner { "   " },
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = RecordingMeals(),
            storedLog = RecordingStoredLog(),
        )

        store.apply(BarcodeIntent.Scan)

        assertEquals(0, opened.engine.requestHistory.size)
        assertEquals("", store.state.value.name)
        assertNull(store.state.value.failure)
        opened.close()
    }

    @Test
    fun catalogHitWithoutAServingDoesNotOpen() = runTest {
        val opened = openStore(responseBody = oatMilkBody, catalogUpc = catalogCode)
        val store = opened.store(
            search = NoServingSearch(),
            meals = RecordingMeals(),
            storedLog = RecordingStoredLog(),
        )

        store.apply(BarcodeIntent.Scan)
        store.apply(BarcodeIntent.Log(mealType = "breakfast"))

        assertEquals(0, opened.engine.requestHistory.size)
        assertEquals("", store.state.value.name)
        assertNull(store.state.value.logged)
        opened.close()
    }

    @Test
    fun blankMealTypeDoesNotLog() = runTest {
        val opened = openStore(responseBody = oatMilkBody, catalogUpc = catalogCode)
        val meals = RecordingMeals()
        val store = opened.store(
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = meals,
            storedLog = RecordingStoredLog(),
        )
        store.apply(BarcodeIntent.Scan)

        store.apply(BarcodeIntent.Log(mealType = " "))

        assertEquals(0, meals.calls)
        assertNull(store.state.value.logged)
        assertEquals("Banana, Medium, 7\" - 7 7/8\" Long", store.state.value.name)
        opened.close()
    }

    @Test
    fun networkMissStoresTheProductMacros() = runTest {
        val opened = openStore(responseBody = oatMilkBody, catalogUpc = null)
        val meals = RecordingMeals()
        val stored = RecordingStoredLog()
        val store = opened.store(
            scanner = BarcodeScanner { networkCode },
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = meals,
            storedLog = stored,
        )

        store.apply(BarcodeIntent.Scan)
        store.apply(BarcodeIntent.Log(mealType = "Breakfast"))

        assertEquals(1, opened.engine.requestHistory.size)
        assertEquals(
            "/api/v2/product/$networkCode.json",
            opened.engine.requestHistory.single().url.encodedPath,
        )
        assertEquals("Oat milk", store.state.value.name)
        assertEquals(0, meals.calls)
        assertEquals(1, stored.calls)
        assertEquals("Breakfast", stored.mealType)
        assertEquals(100_001L, stored.foodId)
        assertEquals(1f, stored.quantity)
        assertEquals(45f, stored.calories)
        assertEquals(1f, stored.protein)
        assertEquals(1.5f, stored.fat)
        assertEquals(6.5f, stored.carbs)
        assertEquals(recordedAt, stored.atEpochMillis)
        assertEquals(utcDate(recordedAt), stored.date)
        assertEquals(45f, store.state.value.logged?.calories)
        assertEquals(100_001L, store.state.value.logged?.foodId)
        opened.close()
    }

    @Test
    fun storedFoodWithoutAServingDoesNotOpen() = runTest {
        val opened = openStore(
            responseBody = oatMilkBody,
            catalogUpc = null,
            hideServings = true,
        )
        val stored = RecordingStoredLog()
        val store = opened.store(
            scanner = BarcodeScanner { networkCode },
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = RecordingMeals(),
            storedLog = stored,
        )

        store.apply(BarcodeIntent.Scan)

        assertEquals(1, opened.engine.requestHistory.size)
        assertEquals("", store.state.value.name)
        assertEquals(0, stored.calls)
        opened.close()
    }

    @Test
    fun failureClearsAnOpenedFood() = runTest {
        val opened = openStore(responseBody = """{""", catalogUpc = null)
        val store = opened.store(
            scanner = BarcodeScanner { networkCode },
            search = SqlDelightFoodSearch(database = opened.catalog),
            meals = RecordingMeals(),
            storedLog = RecordingStoredLog(),
        )

        store.apply(BarcodeIntent.Scan)

        assertEquals("", store.state.value.name)
        assertEquals(0L, store.state.value.foodId)
        assertEquals(BarcodeFailure.Unreadable, store.state.value.failure)
        opened.close()
    }

    @Test
    fun storedLogWritesThePassedCaloriesOntoBreakfast() {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val user = UserDatabase(driver)
        val logged = SqlDelightStoredFoodLog(user = user).log(
            mealType = "Breakfast",
            foodId = 100_001L,
            servingId = 7L,
            quantity = 1f,
            calories = 45f,
            protein = 1f,
            fat = 1.5f,
            carbohydrates = 6.5f,
            atEpochMillis = recordedAt,
            date = 14_112_023,
        )
        val day = SqlDelightDayMeals(user = user).forDate(date = 14_112_023)

        assertEquals(45f, logged.calories)
        assertEquals(1f, logged.protein)
        assertEquals(1.5f, logged.fat)
        assertEquals(6.5f, logged.carbohydrates)
        assertEquals(100_001L, logged.foodId)
        assertEquals(7L, logged.servingId)
        assertEquals(1f, logged.quantity)
        assertEquals(45, day.breakfast)
        assertEquals(45, day.eaten)
        assertEquals(0, day.lunch)
        assertEquals(0, day.dinner)
        assertEquals(0, day.snacks)
        driver.close()
    }
}

private class OpenedStore(
    val catalog: CatalogDatabase,
    val foods: CustomFoodRepository,
    val resolver: BarcodeResolver,
    val engine: MockEngine,
    private val scanner: BarcodeScanner,
    private val clock: FixedClock,
    private val closeBoth: () -> Unit,
) {
    fun store(
        scanner: BarcodeScanner = this.scanner,
        search: FoodSearchRepository,
        meals: MealLogRepository,
        storedLog: StoredFoodLog,
    ): BarcodeStore {
        return BarcodeStore(
            scanner = scanner,
            resolver = resolver,
            search = search,
            foods = foods,
            meals = meals,
            storedLog = storedLog,
            clock = clock,
        )
    }

    fun close() = closeBoth()
}

private fun openStore(
    responseBody: String,
    catalogUpc: String?,
    hideServings: Boolean = false,
): OpenedStore {
    val catalogDriver = inMemorySqlDriver()
    val userDriver = inMemorySqlDriver()
    CatalogDatabase.Schema.create(catalogDriver)
    UserDatabase.Schema.create(userDriver)
    insertThreeFoodFixture(catalogDriver)
    if (catalogUpc != null) {
        catalogDriver.execute(
            identifier = null,
            sql = "UPDATE Food SET upcCode = ? WHERE id = ?",
            parameters = 2,
            binders = {
                bindString(0, catalogUpc)
                bindLong(1, 2L)
            },
        )
    }
    val engine = MockEngine {
        respond(
            content = responseBody,
            status = HttpStatusCode.OK,
            headers = headersOf(
                HttpHeaders.ContentType,
                ContentType.Application.Json.toString(),
            ),
        )
    }
    val realFoods = SqlDelightCustomFoodRepository(user = UserDatabase(userDriver))
    val foods: CustomFoodRepository = if (hideServings) {
        HiddenServings(real = realFoods)
    } else {
        realFoods
    }
    val clock = FixedClock(Instant.fromEpochMilliseconds(recordedAt))
    val resolver = BarcodeResolver(
        catalog = catalogDriver,
        user = userDriver,
        foods = CustomFoodStore(
            foods = foods,
            ids = IncrementingIdGenerator(start = firstCustomFoodId),
            clock = clock,
        ),
        userId = 1L,
        baseUrl = "https://example.test",
        http = mealHttpClient(engine),
    )
    return OpenedStore(
        catalog = CatalogDatabase(catalogDriver),
        foods = foods,
        resolver = resolver,
        engine = engine,
        scanner = BarcodeScanner { catalogCode },
        clock = clock,
        closeBoth = {
            catalogDriver.close()
            userDriver.close()
        },
    )
}

private class RecordingMeals : MealLogRepository {
    var calls: Int = 0
    var mealType: String? = null
    var foodId: Long? = null
    var servingId: Long? = null
    var quantity: Float? = null
    var atEpochMillis: Long? = null
    var date: Int? = null

    override fun logMeal(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood {
        calls += 1
        this.mealType = mealType
        this.foodId = foodId
        this.servingId = servingId
        this.quantity = quantity
        this.atEpochMillis = atEpochMillis
        this.date = date
        return LoggedFood(
            mealId = 1L,
            foodLogId = 2L,
            foodId = foodId,
            servingId = servingId,
            quantity = quantity,
            calories = 105f,
            protein = 1f,
            fat = 1f,
            carbohydrates = 1f,
        )
    }

    override fun loggedFood(foodLogId: Long): LoggedFood? = null
}

private class RecordingStoredLog : StoredFoodLog {
    var calls: Int = 0
    var mealType: String? = null
    var foodId: Long? = null
    var quantity: Float? = null
    var calories: Float? = null
    var protein: Float? = null
    var fat: Float? = null
    var carbs: Float? = null
    var atEpochMillis: Long? = null
    var date: Int? = null

    override fun log(
        mealType: String,
        foodId: Long,
        servingId: Long,
        quantity: Float,
        calories: Float,
        protein: Float,
        fat: Float,
        carbohydrates: Float,
        atEpochMillis: Long,
        date: Int,
    ): LoggedFood {
        calls += 1
        this.mealType = mealType
        this.foodId = foodId
        this.quantity = quantity
        this.calories = calories
        this.protein = protein
        this.fat = fat
        this.carbs = carbohydrates
        this.atEpochMillis = atEpochMillis
        this.date = date
        return LoggedFood(
            mealId = 3L,
            foodLogId = 4L,
            foodId = foodId,
            servingId = servingId,
            quantity = quantity,
            calories = calories,
            protein = protein,
            fat = fat,
            carbohydrates = carbohydrates,
        )
    }
}

private class NoServingSearch : FoodSearchRepository {
    override fun search(
        query: String,
        offset: Int,
        limit: Int,
    ): List<FoodSearchHit> = emptyList()

    override fun firstServingId(foodId: Long): Long? = null
}

private class HiddenServings(
    private val real: CustomFoodRepository,
) : CustomFoodRepository {
    override fun insert(
        id: Long,
        food: NewCustomFood,
        createdAt: Long,
        updatedAt: Long,
    ) {
        real.insert(id = id, food = food, createdAt = createdAt, updatedAt = updatedAt)
    }

    override fun food(id: Long): CustomFood? = real.food(id)

    override fun allFoods(): List<CustomFood> = real.allFoods()

    override fun insertServing(serving: NewCustomServing): CustomServing = real.insertServing(serving)

    override fun servings(foodId: Long): List<CustomServing> = emptyList()

    override fun insertNutrients(
        foodId: Long,
        details: CustomNutrientInput,
        atEpochMillis: Long,
    ): Boolean = real.insertNutrients(foodId = foodId, details = details, atEpochMillis = atEpochMillis)

    override fun nutrients(foodId: Long): CustomNutrientDetails? = real.nutrients(foodId)
}

private fun utcDate(millis: Long): Int {
    val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
    return formatDateToInt(
        day = date.day,
        month = date.month.number,
        year = date.year,
    )
}
