package com.example.cavcals.ui.settings

import android.app.Application
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cavcals.R
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.EnergyUnit
import com.example.cavcals.data.MacroGoals
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.data.Units
import com.example.cavcals.data.UserPreferences
import com.example.cavcals.data.UserPreferencesRepository
import com.example.cavcals.data.UserProfile
import com.example.cavcals.data.UserRepository
import com.example.cavcals.data.UsernameChangeResult
import com.example.cavcals.data.Usernames
import com.example.cavcals.data.WeightUnit
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val email: String? = null,
    /** The saved username, or null if this account has not picked one yet. */
    val username: String? = null,
    val isProfileLoading: Boolean = true,
    val profileLoadFailed: Boolean = false,
    val theme: ThemePreference = ThemePreference.System,
    val weightUnit: WeightUnit = WeightUnit.Grams,
    val energyUnit: EnergyUnit = EnergyUnit.Kcal,
    val goalInputs: GoalInputs = GoalInputs(),
    val hasSavedGoals: Boolean = false,
    @param:StringRes val goalsError: Int? = null,
    val goalsSaved: Boolean = false,
    val usernameInput: String = "",
    @param:StringRes val usernameError: Int? = null,
    val isSavingUsername: Boolean = false,
    val usernameSaved: Boolean = false,
    @param:StringRes val themeError: Int? = null,
)

/** The text in the four goal fields. Energy is in the user's unit (kcal or kJ). */
data class GoalInputs(
    val calories: String = "",
    val protein: String = "",
    val carbs: String = "",
    val fat: String = "",
) {
    companion object {
        fun from(goals: MacroGoals?, energyUnit: EnergyUnit): GoalInputs =
            if (goals == null) {
                GoalInputs()
            } else {
                GoalInputs(
                    calories = Units.energy(goals.calories.toDouble(), energyUnit).toString(),
                    protein = goals.protein.toString(),
                    carbs = goals.carbs.toString(),
                    fat = goals.fat.toString(),
                )
            }
    }
}

/**
 * Settings tab: username (Firestore, shared with friends) plus the phone's own settings in
 * DataStore: light/dark mode, units, and daily macro goals.
 *
 * Saved values come live from users/{uid} and from [UserPreferencesRepository]; this ViewModel
 * only owns the text being typed and the save status. Because it's a ViewModel, typed text
 * survives rotation. Username uniqueness is decided by Firestore (see
 * [UserRepository.changeUsername]), not here: the format check below is just instant feedback.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = UserPreferencesRepository.get(application)

    private data class Form(
        val usernameInput: String = "",
        @param:StringRes val usernameError: Int? = null,
        val isSavingUsername: Boolean = false,
        val usernameSaved: Boolean = false,
        @param:StringRes val themeError: Int? = null,
        /** null = not editing, so the fields show the saved goals. */
        val goalInputs: GoalInputs? = null,
        @param:StringRes val goalsError: Int? = null,
        val goalsSaved: Boolean = false,
    )

    private sealed interface ProfileResult {
        data object Loading : ProfileResult
        data class Loaded(val profile: UserProfile) : ProfileResult
        data object Failed : ProfileResult
    }

    private val form = MutableStateFlow(Form())

    private val profile = AuthRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(ProfileResult.Loaded(UserProfile(username = null)))
        } else {
            UserRepository.profile(user.uid)
                .map<UserProfile, ProfileResult> { ProfileResult.Loaded(it) }
                .onStart { emit(ProfileResult.Loading) }
                .catch { emit(ProfileResult.Failed) }
        }
    }

    val uiState: StateFlow<SettingsUiState> =
        combine(
            AuthRepository.currentUser,
            profile,
            preferencesRepository.preferences,
            form,
        ) { user, result, prefs: UserPreferences, form ->
            val loaded = (result as? ProfileResult.Loaded)?.profile
            SettingsUiState(
                email = user?.email,
                username = loaded?.username,
                isProfileLoading = result is ProfileResult.Loading,
                profileLoadFailed = result is ProfileResult.Failed,
                theme = prefs.theme,
                weightUnit = prefs.weightUnit,
                energyUnit = prefs.energyUnit,
                goalInputs = form.goalInputs ?: GoalInputs.from(prefs.goals, prefs.energyUnit),
                hasSavedGoals = prefs.goals != null,
                goalsError = form.goalsError,
                goalsSaved = form.goalsSaved,
                usernameInput = form.usernameInput,
                usernameError = form.usernameError,
                isSavingUsername = form.isSavingUsername,
                usernameSaved = form.usernameSaved,
                themeError = form.themeError,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onUsernameInputChange(input: String) {
        form.update { it.copy(usernameInput = input, usernameError = null, usernameSaved = false) }
    }

    fun onSaveUsernameClick() {
        val current = form.value
        if (current.isSavingUsername) return
        val uid = AuthRepository.currentUser.value?.uid ?: return

        val newName = current.usernameInput.trim()
        val formatError = when (Usernames.validate(newName)) {
            Usernames.Problem.Blank -> R.string.settings_username_error_blank
            Usernames.Problem.TooShort,
            Usernames.Problem.TooLong -> R.string.settings_username_error_length
            Usernames.Problem.InvalidCharacters -> R.string.settings_username_error_characters
            null -> if (newName == uiState.value.username) R.string.settings_username_error_same else null
        }
        if (formatError != null) {
            form.update { it.copy(usernameError = formatError, usernameSaved = false) }
            return
        }

        form.update { it.copy(usernameInput = newName, isSavingUsername = true, usernameError = null, usernameSaved = false) }
        viewModelScope.launch {
            try {
                when (UserRepository.changeUsername(uid, newName)) {
                    UsernameChangeResult.Changed ->
                        form.update { it.copy(usernameInput = "", isSavingUsername = false, usernameSaved = true) }
                    UsernameChangeResult.Taken ->
                        form.update { it.copy(isSavingUsername = false, usernameError = R.string.settings_username_error_taken) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Username change failed: ${e.javaClass.simpleName}: ${e.message}")
                form.update { it.copy(isSavingUsername = false, usernameError = messageFor(e)) }
            }
        }
    }

    /** The Dark mode switch. The screen passes the new state; the choice is saved on this phone. */
    fun onDarkModeChange(dark: Boolean) =
        saveTheme(if (dark) ThemePreference.Dark else ThemePreference.Light)

    fun onUseSystemThemeClick() = saveTheme(ThemePreference.System)

    // DataStore emits the new value to every collector as soon as the write lands, so the app
    // recolors right away without any loading state.
    private fun saveTheme(theme: ThemePreference) {
        form.update { it.copy(themeError = null) }
        savePreference({ preferencesRepository.setTheme(theme) }) {
            form.update { it.copy(themeError = R.string.settings_theme_error) }
        }
    }

    // A failed unit write is only logged: the chip simply stays on the old unit, which is
    // feedback enough for a one-tap setting.
    fun onWeightUnitChange(unit: WeightUnit) =
        savePreference({ preferencesRepository.setWeightUnit(unit) }, onError = {})

    fun onEnergyUnitChange(unit: EnergyUnit) {
        // Calorie goal text is in the old unit, so drop any unsaved edit and show the saved goal
        // converted to the new unit.
        form.update { it.copy(goalInputs = null, goalsError = null, goalsSaved = false) }
        savePreference({ preferencesRepository.setEnergyUnit(unit) }, onError = {})
    }

    /** Typing in a goal field. Digits only, at most 5 (enough for 10,000 kcal in kJ). */
    fun onGoalInputsChange(inputs: GoalInputs) {
        fun clean(text: String) = text.filter(Char::isDigit).take(5)
        form.update {
            it.copy(
                goalInputs = GoalInputs(clean(inputs.calories), clean(inputs.protein), clean(inputs.carbs), clean(inputs.fat)),
                goalsError = null,
                goalsSaved = false,
            )
        }
    }

    fun onSaveGoalsClick() {
        val state = uiState.value
        val result = parseGoals(state.goalInputs, state.energyUnit)
        if (result is GoalsParse.Invalid) {
            form.update { it.copy(goalsError = result.message, goalsSaved = false) }
            return
        }
        val goals = (result as GoalsParse.Valid).goals
        savePreference(
            save = {
                preferencesRepository.setGoals(goals)
                form.update { it.copy(goalInputs = null, goalsError = null, goalsSaved = true) }
            },
            onError = { form.update { it.copy(goalsError = R.string.settings_save_error) } },
        )
    }

    fun onClearGoalsClick() {
        savePreference(
            save = {
                preferencesRepository.setGoals(null)
                form.update { it.copy(goalInputs = null, goalsError = null, goalsSaved = false) }
            },
            onError = { form.update { it.copy(goalsError = R.string.settings_save_error) } },
        )
    }

    fun onSignOut() = AuthRepository.signOut()

    private fun savePreference(save: suspend () -> Unit, onError: () -> Unit) {
        viewModelScope.launch {
            try {
                save()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Preference save failed: ${e.javaClass.simpleName}: ${e.message}")
                onError()
            }
        }
    }

    @StringRes
    private fun messageFor(error: Exception): Int = when {
        error is FirebaseNetworkException -> R.string.settings_error_network
        error is FirebaseFirestoreException &&
            error.code == FirebaseFirestoreException.Code.UNAVAILABLE -> R.string.settings_error_network
        error is FirebaseFirestoreException &&
            error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.settings_error_permission
        else -> R.string.settings_username_error_unknown
    }

    internal sealed interface GoalsParse {
        data class Valid(val goals: MacroGoals) : GoalsParse
        data class Invalid(@param:StringRes val message: Int) : GoalsParse
    }

    internal companion object {
        const val TAG = "SettingsViewModel"

        /** Checks the four goal fields and converts the energy goal to kcal for storage. */
        fun parseGoals(inputs: GoalInputs, energyUnit: EnergyUnit): GoalsParse {
            val energy = inputs.calories.toIntOrNull()
            val protein = inputs.protein.toIntOrNull()
            val carbs = inputs.carbs.toIntOrNull()
            val fat = inputs.fat.toIntOrNull()
            if (energy == null || protein == null || carbs == null || fat == null) {
                return GoalsParse.Invalid(R.string.settings_goals_error_missing)
            }
            val kcal = Units.energyToKcal(energy, energyUnit)
            if (kcal !in 500..10_000 || listOf(protein, carbs, fat).any { it !in 0..1_000 }) {
                return GoalsParse.Invalid(R.string.settings_goals_error_range)
            }
            return GoalsParse.Valid(MacroGoals(kcal, protein, carbs, fat))
        }
    }
}
