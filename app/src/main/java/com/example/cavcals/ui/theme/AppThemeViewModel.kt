package com.example.cavcals.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.data.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The app-wide light/dark choice. MainActivity reads it to pick the theme for every screen.
 *
 * It follows the signed-in user's users/{uid}.theme live, so the app picks up the saved choice on
 * login and app start, and a toggle in Settings recolors everything at once. Signed out, or with
 * nothing saved, it is [ThemePreference.System], which follows the phone's setting.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppThemeViewModel : ViewModel() {

    val themePreference: StateFlow<ThemePreference> = AuthRepository.currentUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(ThemePreference.System)
            } else {
                UserRepository.profile(user.uid)
                    .map { it.theme }
                    // If the profile can't be read (offline with no cache, rules), fall back to the phone's setting.
                    .catch { emit(ThemePreference.System) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemePreference.System)
}
