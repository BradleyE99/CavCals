package com.example.cavcals.ui.theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cavcals.data.UserPreferences
import com.example.cavcals.data.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * The app-wide settings from DataStore: theme, units and macro goals. MainActivity reads it once
 * and hands the values down, so a change in Settings recolors and re-formats every screen at once.
 *
 * Settings live on the phone, so they apply before sign-in too. With nothing saved the theme is
 * [com.example.cavcals.data.ThemePreference.System], which follows the phone's setting.
 */
class AppThemeViewModel(application: Application) : AndroidViewModel(application) {

    val preferences: StateFlow<UserPreferences> = UserPreferencesRepository.get(application)
        .preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())
}
