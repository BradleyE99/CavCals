package com.example.cavcals.ui.settings

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cavcals.R
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.data.UserProfile
import com.example.cavcals.data.UserRepository
import com.example.cavcals.data.UsernameChangeResult
import com.example.cavcals.data.Usernames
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
    val usernameInput: String = "",
    @param:StringRes val usernameError: Int? = null,
    val isSavingUsername: Boolean = false,
    val usernameSaved: Boolean = false,
    @param:StringRes val themeError: Int? = null,
)

/**
 * Settings tab: shows and changes the username, and switches light/dark mode.
 *
 * The saved values come live from users/{uid}; this ViewModel only owns the text being typed and
 * the save status. Uniqueness is decided by Firestore (see [UserRepository.changeUsername]), not
 * here: the format check below is just instant feedback.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel : ViewModel() {

    private data class Form(
        val usernameInput: String = "",
        @param:StringRes val usernameError: Int? = null,
        val isSavingUsername: Boolean = false,
        val usernameSaved: Boolean = false,
        @param:StringRes val themeError: Int? = null,
    )

    private sealed interface ProfileResult {
        data object Loading : ProfileResult
        data class Loaded(val profile: UserProfile) : ProfileResult
        data object Failed : ProfileResult
    }

    private val form = MutableStateFlow(Form())

    private val profile = AuthRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(ProfileResult.Loaded(UserProfile(username = null, theme = ThemePreference.System)))
        } else {
            UserRepository.profile(user.uid)
                .map<UserProfile, ProfileResult> { ProfileResult.Loaded(it) }
                .onStart { emit(ProfileResult.Loading) }
                .catch { emit(ProfileResult.Failed) }
        }
    }

    val uiState: StateFlow<SettingsUiState> =
        combine(AuthRepository.currentUser, profile, form) { user, result, form ->
            val loaded = (result as? ProfileResult.Loaded)?.profile
            SettingsUiState(
                email = user?.email,
                username = loaded?.username,
                isProfileLoading = result is ProfileResult.Loading,
                profileLoadFailed = result is ProfileResult.Failed,
                theme = loaded?.theme ?: ThemePreference.System,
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

    /** The Dark mode switch. The screen passes the new state; the choice is saved per user. */
    fun onDarkModeChange(dark: Boolean) =
        saveTheme(if (dark) ThemePreference.Dark else ThemePreference.Light)

    fun onUseSystemThemeClick() = saveTheme(ThemePreference.System)

    private fun saveTheme(theme: ThemePreference) {
        val uid = AuthRepository.currentUser.value?.uid ?: return
        form.update { it.copy(themeError = null) }
        // No loading state: Firestore shows the local write to listeners immediately, so the app
        // recolors right away. The await only finishes once the server has it.
        viewModelScope.launch {
            try {
                UserRepository.setTheme(uid, theme)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Theme save failed: ${e.javaClass.simpleName}: ${e.message}")
                form.update { it.copy(themeError = R.string.settings_theme_error) }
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

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
