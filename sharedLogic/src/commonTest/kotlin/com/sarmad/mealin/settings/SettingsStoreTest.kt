package com.sarmad.mealin.settings

// Store: docs/decisions/2026-11-27-screen-store-in-shared-logic.md
// Strings: docs/decisions/2026-11-27-strings-stay-in-the-apps.md
// Locale: docs/decisions/2026-11-27-clock-ids-locale-passed-in.md
//
// The legacy set-unit use cases write a unit string through a repository.
// The next state is that code. The language intent stores the code es.
// The state does not contain a translated word. Profile updates write the
// rows from user migration 1.sqm. Height stays the stored centimetres.

import app.cash.sqldelight.db.SqlDriver
import com.sarmad.mealin.db.UserDatabase
import com.sarmad.mealin.db.inMemorySqlDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SettingsStoreTest {

    @Test
    fun waterUnitIntentSetsOzAndTheNextStateReadsOz() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        store.apply(SettingsIntent.SetWaterUnit(unit = "oz"))

        assertEquals("oz", store.state.value.waterUnit)
        assertEquals("lb", store.state.value.weightUnit)
        assertEquals("cm", store.state.value.heightUnit)
        assertEquals("en", store.state.value.languageCode)
        assertEquals(180, store.state.value.heightCm)
        assertEquals(
            "oz",
            fixture.database.userPreferenceQueries.preference().executeAsOne().waterUnit,
        )
        assertEquals("oz", fixture.store().state.value.waterUnit)
        fixture.close()
    }

    @Test
    fun languageIntentStoresEsAndTheStateHasNoTranslatedWord() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        store.apply(SettingsIntent.SetLanguage(languageCode = "es"))

        val state = store.state.value
        assertEquals("es", state.languageCode)
        assertEquals("es", fixture.store().state.value.languageCode)
        assertEquals(
            "es",
            fixture.database.userPreferenceQueries.preference().executeAsOne().languageCode,
        )
        val words = stringFields(state)
        assertTrue(words.none { word -> word.any { character -> character.isWhitespace() } })
        assertTrue(words.none { word -> word == "Spanish" || word == "español" || word == "Espanol" })
        assertEquals("ml", state.waterUnit)
        fixture.close()
    }

    @Test
    fun storedUnitsAndHeightAreTheProfileCodes() = runTest {
        val fixture = seededProfile()
        val state = fixture.store().state.value

        assertEquals("lb", state.weightUnit)
        assertEquals("ml", state.waterUnit)
        assertEquals("cm", state.heightUnit)
        assertEquals("en", state.languageCode)
        assertEquals(180, state.heightCm)
        assertEquals(30, state.ageYears)
        assertEquals("MALE", state.gender)
        assertEquals("MOSTLY_SEATED", state.activityLevel)
        fixture.close()
    }

    @Test
    fun weightUnitIntentStoresTheCode() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        store.apply(SettingsIntent.SetWeightUnit(unit = "kg"))

        assertEquals("kg", store.state.value.weightUnit)
        assertEquals("ml", store.state.value.waterUnit)
        assertEquals(
            "kg",
            fixture.database.userPreferenceQueries.preference().executeAsOne().weightUnit,
        )
        assertEquals("kg", fixture.store().state.value.weightUnit)
        fixture.close()
    }

    @Test
    fun heightUnitIntentStoresTheCodeAndKeepsTheStoredHeight() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        store.apply(SettingsIntent.SetHeightUnit(unit = "ft"))

        val state = store.state.value
        assertEquals("ft", state.heightUnit)
        assertEquals(180, state.heightCm)
        assertTrue(stringFields(state).none { word -> word.contains("'") })
        assertTrue(stringFields(state).none { word -> word.any { character -> character.isWhitespace() } })
        assertEquals(
            "ft",
            fixture.database.userPreferenceQueries.preference().executeAsOne().heightUnit,
        )
        assertEquals(180, fixture.database.userProfileQueries.profile().executeAsOne().heightCm.toInt())
        fixture.close()
    }

    @Test
    fun updateProfileFieldWritesGenderHeightOrAge() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        store.apply(SettingsIntent.UpdateProfileField(fieldName = "gender", value = "FEMALE"))
        assertEquals("FEMALE", store.state.value.gender)
        assertEquals(180, store.state.value.heightCm)
        assertEquals(30, store.state.value.ageYears)

        store.apply(SettingsIntent.UpdateProfileField(fieldName = "height", value = 170))
        assertEquals(170, store.state.value.heightCm)
        assertEquals("FEMALE", store.state.value.gender)

        store.apply(SettingsIntent.UpdateProfileField(fieldName = "age", value = 41))
        assertEquals(41, store.state.value.ageYears)
        assertEquals("MOSTLY_SEATED", store.state.value.activityLevel)
        assertEquals("lb", store.state.value.weightUnit)

        val profile = fixture.database.userProfileQueries.profile().executeAsOne()
        assertEquals("FEMALE", profile.gender)
        assertEquals(170, profile.heightCm.toInt())
        assertEquals(41, profile.ageYears.toInt())
        assertEquals("MOSTLY_SEATED", profile.activityLevel)
        fixture.close()
    }

    @Test
    fun unknownProfileFieldThrowsAndLeavesTheRow() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        val error = catchThrowable {
            store.apply(SettingsIntent.UpdateProfileField(fieldName = "name", value = "Ada"))
        }

        assertTrue(error is IllegalArgumentException)
        assertEquals("Invalid field name: name", error.message)
        assertEquals("MALE", store.state.value.gender)
        assertEquals(180, store.state.value.heightCm)
        assertEquals(30, store.state.value.ageYears)
        fixture.close()
    }

    @Test
    fun heightFieldRejectsANonInteger() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        val error = catchThrowable {
            store.apply(SettingsIntent.UpdateProfileField(fieldName = "height", value = "170"))
        }

        assertTrue(error is ClassCastException)
        assertEquals(180, store.state.value.heightCm)
        fixture.close()
    }

    @Test
    fun replaceProfileWritesHeightAgeAndGender() = runTest {
        val fixture = seededProfile()
        val store = fixture.store()

        store.apply(
            SettingsIntent.ReplaceProfile(
                heightCm = 165,
                ageYears = 44,
                gender = "FEMALE",
            ),
        )

        val state = store.state.value
        assertEquals(165, state.heightCm)
        assertEquals(44, state.ageYears)
        assertEquals("FEMALE", state.gender)
        assertEquals("MOSTLY_SEATED", state.activityLevel)
        assertEquals("lb", state.weightUnit)
        assertEquals("ml", state.waterUnit)
        assertEquals("cm", state.heightUnit)
        assertEquals("en", state.languageCode)
        val profile = fixture.database.userProfileQueries.profile().executeAsOne()
        assertEquals(165, profile.heightCm.toInt())
        assertEquals(44, profile.ageYears.toInt())
        assertEquals("FEMALE", profile.gender)
        assertEquals("MOSTLY_SEATED", profile.activityLevel)
        fixture.close()
    }

    @Test
    fun missingProfileReadsZeroHeightAndNullCodes() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        val state = SettingsStore(SqlDelightSettingsRepository(database)).state.value

        assertEquals(0, state.heightCm)
        assertNull(state.weightUnit)
        assertNull(state.waterUnit)
        assertNull(state.heightUnit)
        assertNull(state.languageCode)
        assertNull(state.ageYears)
        assertNull(state.gender)
        assertNull(state.activityLevel)
        driver.close()
    }

    @Test
    fun zeroHeightReadsAsZero() = runTest {
        val fixture = seededProfile(heightCm = 0)
        val state = fixture.store().state.value

        assertEquals(0, state.heightCm)
        assertEquals("cm", state.heightUnit)
        fixture.close()
    }

    @Test
    fun waterUnitWithoutAProfileRowDoesNotInsert() = runTest {
        val driver = inMemorySqlDriver()
        UserDatabase.Schema.create(driver)
        val database = UserDatabase(driver)
        val store = SettingsStore(SqlDelightSettingsRepository(database))

        store.apply(SettingsIntent.SetWaterUnit(unit = "oz"))

        assertNull(store.state.value.waterUnit)
        assertNull(database.userPreferenceQueries.preference().executeAsOneOrNull())
        driver.close()
    }
}

private class Fixture(
    val driver: SqlDriver,
    val database: UserDatabase,
) {
    fun store(): SettingsStore = SettingsStore(SqlDelightSettingsRepository(database))

    fun close() {
        driver.close()
    }
}

private fun seededProfile(heightCm: Long = 180): Fixture {
    val driver = inMemorySqlDriver()
    UserDatabase.Schema.create(driver)
    val database = UserDatabase(driver)
    database.userProfileQueries.insertProfile(
        heightCm = heightCm,
        ageYears = 30,
        gender = "MALE",
        activityLevel = "MOSTLY_SEATED",
    )
    database.userPreferenceQueries.insertPreference(
        weightUnit = "lb",
        waterUnit = "ml",
        heightUnit = "cm",
        languageCode = "en",
        calorieBudget = 0,
        waterTargetMillilitres = 0,
        targetWeightLb = 0,
    )
    return Fixture(
        driver = driver,
        database = database,
    )
}

private fun stringFields(state: SettingsState): List<String> {
    return listOfNotNull(
        state.weightUnit,
        state.waterUnit,
        state.heightUnit,
        state.languageCode,
        state.gender,
        state.activityLevel,
    )
}

private suspend fun catchThrowable(block: suspend () -> Unit): Throwable? {
    return try {
        block()
        null
    } catch (error: Throwable) {
        error
    }
}
