package com.example.cavcals.ui.home

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.cavcals.R
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.UserRepository
import com.example.cavcals.ui.analyze.AnalyzeMacrosScreen
import com.example.cavcals.ui.compare.MacroCompareScreen
import com.example.cavcals.ui.friends.FriendsScreen
import com.example.cavcals.ui.profile.ProfileScreen
import com.example.cavcals.ui.settings.SettingsScreen
import kotlinx.coroutines.CancellationException

/** The bottom-nav tabs, in the order they appear (Settings is last, at the right end). */
enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Calendar(R.string.tab_calendar, R.drawable.ic_tab_calendar),
    Home(R.string.tab_home, R.drawable.ic_tab_home),
    Macro(R.string.tab_macro, R.drawable.ic_tab_macro),
    Friends(R.string.tab_friends, R.drawable.ic_tab_friends),
    Settings(R.string.tab_settings, R.drawable.ic_tab_settings),
}

/**
 * The signed-in app: a bottom navigation bar with Calendar, Home (Analyze Macros), Macro,
 * Friends, and Settings.
 *
 * The selected tab is one piece of saveable state rather than a Navigation Compose graph.
 * Analogy: it's a TV remote with a few channel buttons, not a browser with history. With only
 * flat tabs and no deep links yet, that is all we need. If the app later gets detail
 * screens (a meal detail, a group page), switch this to Navigation Compose (Lecture 07).
 */
@Composable
fun CavCalsApp() {
    var selectedTab by rememberSaveable { mutableStateOf(Tab.Home) }

    // Accounts that chose a username before the Friends tab existed have no searchable public
    // profile yet. Create it once per sign-in; failures (offline) just retry next launch.
    val uid = AuthRepository.currentUser.collectAsState().value?.uid
    LaunchedEffect(uid) {
        if (uid != null) {
            try {
                UserRepository.syncPublicProfile(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CavCalsApp", "Public profile sync failed: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
    }

    // Back from any other tab returns to Home first; Back on Home leaves the app.
    BackHandler(enabled = selectedTab != Tab.Home) { selectedTab = Tab.Home }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (selectedTab) {
            Tab.Calendar -> ProfileScreen(modifier = contentModifier)
            Tab.Home -> AnalyzeMacrosScreen(modifier = contentModifier)
            Tab.Macro -> MacroCompareScreen(modifier = contentModifier)
            Tab.Friends -> FriendsScreen(modifier = contentModifier)
            Tab.Settings -> SettingsScreen(modifier = contentModifier)
        }
    }
}
