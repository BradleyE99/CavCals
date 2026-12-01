package com.example.cavcals

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.ThemePreference
import com.example.cavcals.ui.home.CavCalsApp
import com.example.cavcals.ui.login.LoginScreen
import com.example.cavcals.ui.theme.AppThemeViewModel
import com.example.cavcals.ui.theme.CavCalsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The signed-in user's saved light/dark choice (users/{uid}.theme), or the phone's
            // setting when nothing is saved. Every screen sits inside CavCalsTheme, so changing it
            // in Settings recolors the whole app at once.
            val themeViewModel: AppThemeViewModel = viewModel()
            val themePreference by themeViewModel.themePreference.collectAsStateWithLifecycle()
            val darkTheme = when (themePreference) {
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
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        LoginScreen(modifier = Modifier.padding(innerPadding))
                    }
                } else {
                    // CavCalsApp has its own Scaffold with the bottom navigation bar.
                    CavCalsApp()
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
