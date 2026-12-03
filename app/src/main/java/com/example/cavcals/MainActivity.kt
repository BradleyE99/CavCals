package com.example.cavcals

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.ui.common.LocalUserPreferences
import com.example.cavcals.ui.home.CavCalsApp
import com.example.cavcals.ui.login.LoginScreen
import com.example.cavcals.ui.theme.AppThemeViewModel
import com.example.cavcals.ui.theme.CavCalsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Settings saved in DataStore on this phone (theme, units, goals). With no saved theme
            // the app follows the phone's setting. Every screen sits inside CavCalsTheme and
            // LocalUserPreferences, so a change in Settings updates the whole app at once.
            val themeViewModel: AppThemeViewModel = viewModel()
            val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (preferences.theme) {
                ThemePreference.Dark -> true
                ThemePreference.Light -> false
                ThemePreference.System -> isSystemInDarkTheme()
            }

            // The status and navigation bar icons follow the app's theme, not just the phone's,
            // so they stay readable when the app is dark and the phone is light (or the reverse).
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_NAV_SCRIM, DARK_NAV_SCRIM) { darkTheme },
                )
            }

            CompositionLocalProvider(LocalUserPreferences provides preferences) {
                CavCalsTheme(darkTheme = darkTheme) {
                    // The Firebase session decides which screen is shown. AuthRepository starts with
                    // the user Firebase restored from disk, so a relaunch with a valid session opens
                    // the signed-in app directly. After a successful login (or a sign-out), Firebase's
                    // auth state listener emits the change and this branch switches on its own; the
                    // login and sign-out code never navigate.
                    val currentUser by AuthRepository.currentUser.collectAsStateWithLifecycle()

                    // Login and the signed-in app replace each other instead of being stacked, so
                    // there is no Login entry behind the signed-in app. Back from Home leaves the app
                    // rather than reopening Login while the session is active.
                    if (currentUser == null) {
                        // LoginScreen draws behind the status bar itself (its navy header) and pads
                        // its own form for the system bars and keyboard.
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            LoginScreen()
                        }
                    } else {
                        // CavCalsApp has its own Scaffold with the bottom navigation bar.
                        CavCalsApp()
                    }
                }
            }
        }
    }

    private companion object {
        // The same scrims enableEdgeToEdge() uses by default for 3-button navigation.
        val LIGHT_NAV_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_NAV_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
