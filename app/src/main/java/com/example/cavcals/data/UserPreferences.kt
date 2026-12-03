package com.example.cavcals.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Light or dark mode. [System] means no choice is saved, so the app follows the phone. */
enum class ThemePreference(val storedValue: String?) {
    System(null),
    Light("light"),
    Dark("dark");

    companion object {
        fun fromStored(value: String?): ThemePreference =
            entries.firstOrNull { it.storedValue != null && it.storedValue == value } ?: System
    }
}

/** How portion sizes are shown and typed. Macros (protein, carbs, fat) always stay in grams. */
enum class WeightUnit { Grams, Ounces }

/** How food energy is shown: kilocalories (US labels) or kilojoules (EU/Australia labels). */
enum class EnergyUnit { Kcal, Kilojoules }

/** Daily targets. Calories are always stored in kcal; the screens convert for display. */
data class MacroGoals(val calories: Int, val protein: Int, val carbs: Int, val fat: Int)

/** Everything the app keeps in DataStore, with the defaults used before anything is saved. */
data class UserPreferences(
    val theme: ThemePreference = ThemePreference.System,
    val weightUnit: WeightUnit = WeightUnit.Grams,
    val energyUnit: EnergyUnit = EnergyUnit.Kcal,
    /** null until the user saves goals in Settings. */
    val goals: MacroGoals? = null,
)

// One DataStore per file per process. The delegate makes sure of that, which is why it sits at
// the top level instead of inside the repository.
private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

/**
 * App settings stored on the phone with Jetpack Preferences DataStore.
 *
 * DataStore is a small key/value file (like SharedPreferences) with two upgrades: reads come back
 * as a [Flow], so the UI updates by itself when a value changes, and writes run off the main
 * thread as one transaction. Analogy: SharedPreferences is a notebook you have to re-read;
 * DataStore is a group chat that pings every screen when someone changes a setting.
 *
 * These settings belong to the phone, not the account: they work before sign-in (the login
 * screen follows the theme too) and need no network.
 */
class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    val preferences: Flow<UserPreferences> = dataStore.data
        // A damaged or unreadable file shouldn't crash the app; fall back to the defaults.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toUserPreferences() }

    suspend fun setTheme(theme: ThemePreference) {
        dataStore.edit { prefs ->
            val value = theme.storedValue
            if (value == null) prefs.remove(Keys.THEME) else prefs[Keys.THEME] = value
        }
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        dataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    suspend fun setEnergyUnit(unit: EnergyUnit) {
        dataStore.edit { it[Keys.ENERGY_UNIT] = unit.name }
    }

    /** Saves all four goals together, or clears them with null. */
    suspend fun setGoals(goals: MacroGoals?) {
        dataStore.edit { prefs ->
            if (goals == null) {
                prefs.remove(Keys.GOAL_CALORIES)
                prefs.remove(Keys.GOAL_PROTEIN)
                prefs.remove(Keys.GOAL_CARBS)
                prefs.remove(Keys.GOAL_FAT)
            } else {
                prefs[Keys.GOAL_CALORIES] = goals.calories
                prefs[Keys.GOAL_PROTEIN] = goals.protein
                prefs[Keys.GOAL_CARBS] = goals.carbs
                prefs[Keys.GOAL_FAT] = goals.fat
            }
        }
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val calories = this[Keys.GOAL_CALORIES]
        val protein = this[Keys.GOAL_PROTEIN]
        val carbs = this[Keys.GOAL_CARBS]
        val fat = this[Keys.GOAL_FAT]
        return UserPreferences(
            theme = ThemePreference.fromStored(this[Keys.THEME]),
            weightUnit = enumOrDefault(this[Keys.WEIGHT_UNIT], WeightUnit.Grams),
            energyUnit = enumOrDefault(this[Keys.ENERGY_UNIT], EnergyUnit.Kcal),
            goals = if (calories != null && protein != null && carbs != null && fat != null) {
                MacroGoals(calories, protein, carbs, fat)
            } else {
                null
            },
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val ENERGY_UNIT = stringPreferencesKey("energy_unit")
        val GOAL_CALORIES = intPreferencesKey("goal_calories_kcal")
        val GOAL_PROTEIN = intPreferencesKey("goal_protein_g")
        val GOAL_CARBS = intPreferencesKey("goal_carbs_g")
        val GOAL_FAT = intPreferencesKey("goal_fat_g")
    }

    companion object {
        @Volatile private var instance: UserPreferencesRepository? = null

        /** The app-wide repository. Every ViewModel shares it, so they all see the same values. */
        fun get(context: Context): UserPreferencesRepository =
            instance ?: synchronized(this) {
                instance ?: UserPreferencesRepository(
                    context.applicationContext.userPreferencesDataStore,
                ).also { instance = it }
            }
    }
}
