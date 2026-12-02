package com.example.cavcals.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Runs the real DataStore against a file in a temp folder. Preferences DataStore is plain
 * Kotlin/JVM, so this needs no emulator.
 */
class UserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val repository by lazy {
        UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope) {
                tempFolder.newFile("test.preferences_pb").also { it.delete() }
            },
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun defaultsBeforeAnythingIsSaved() = runBlocking {
        assertEquals(UserPreferences(), repository.preferences.first())
    }

    @Test
    fun themeIsSavedAndSystemClearsIt() = runBlocking {
        repository.setTheme(ThemePreference.Dark)
        assertEquals(ThemePreference.Dark, repository.preferences.first().theme)

        repository.setTheme(ThemePreference.System)
        assertEquals(ThemePreference.System, repository.preferences.first().theme)
    }

    @Test
    fun unitsAreSaved() = runBlocking {
        repository.setWeightUnit(WeightUnit.Ounces)
        repository.setEnergyUnit(EnergyUnit.Kilojoules)
        val prefs = repository.preferences.first()
        assertEquals(WeightUnit.Ounces, prefs.weightUnit)
        assertEquals(EnergyUnit.Kilojoules, prefs.energyUnit)
    }

    @Test
    fun goalsAreSavedAndCleared() = runBlocking {
        val goals = MacroGoals(calories = 2200, protein = 160, carbs = 250, fat = 70)
        repository.setGoals(goals)
        assertEquals(goals, repository.preferences.first().goals)

        repository.setGoals(null)
        assertNull(repository.preferences.first().goals)
    }

    @Test
    fun themeReadsStoredValues() {
        assertEquals(ThemePreference.Dark, ThemePreference.fromStored("dark"))
        assertEquals(ThemePreference.Light, ThemePreference.fromStored("light"))
        assertEquals(ThemePreference.System, ThemePreference.fromStored(null))
        assertEquals(ThemePreference.System, ThemePreference.fromStored("purple"))
    }
}
