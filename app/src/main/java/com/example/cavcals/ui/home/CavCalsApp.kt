package com.example.cavcals.ui.home

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.cavcals.R
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.UserRepository
import com.example.cavcals.ui.analyze.AnalyzeMacrosScreen
import com.example.cavcals.ui.common.LocalBottomBarInset
import com.example.cavcals.ui.compare.MacroCompareScreen
import com.example.cavcals.ui.friends.FriendsScreen
import com.example.cavcals.ui.profile.ProfileScreen
import com.example.cavcals.ui.settings.SettingsScreen
import com.example.cavcals.ui.theme.cav
import kotlinx.coroutines.CancellationException

/** The bottom-bar destinations, left to right. [Home] is the raised Scan button in the middle. */
enum class Tab(@param:StringRes val label: Int, val icon: ImageVector) {
    Calendar(R.string.tab_calendar, Icons.Rounded.CalendarMonth),
    Macro(R.string.tab_macro, Icons.Rounded.Leaderboard),
    Home(R.string.tab_home, Icons.Rounded.CameraAlt),
    Friends(R.string.tab_friends, Icons.Rounded.Groups),
    Settings(R.string.tab_settings, Icons.Rounded.Settings),
}

/**
 * The signed-in app: a floating bottom bar with Calendar, Macro, a raised Scan button (the
 * Analyze screen), Friends, and Settings.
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

    // Back from any other tab returns to Scan first; Back on Scan leaves the app.
    BackHandler(enabled = selectedTab != Tab.Home) { selectedTab = Tab.Home }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { CavBottomBar(selected = selectedTab, onSelect = { selectedTab = it }) },
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(220, delayMillis = 60), initialScale = 0.97f))
                    .togetherWith(fadeOut(tween(90)))
            },
            label = "tab",
        ) { tab ->
            // Only the top inset is applied here. Content scrolls behind the floating bar, and each
            // screen pads its list's end by LocalBottomBarInset so nothing stays hidden under it.
            val contentModifier = Modifier.padding(top = innerPadding.calculateTopPadding())
            CompositionLocalProvider(LocalBottomBarInset provides innerPadding.calculateBottomPadding()) {
                when (tab) {
                    Tab.Calendar -> ProfileScreen(modifier = contentModifier)
                    Tab.Home -> AnalyzeMacrosScreen(modifier = contentModifier)
                    Tab.Macro -> MacroCompareScreen(modifier = contentModifier)
                    Tab.Friends -> FriendsScreen(modifier = contentModifier)
                    Tab.Settings -> SettingsScreen(modifier = contentModifier)
                }
            }
        }
    }
}

/** Rounded bar floating above the system navigation, with the Scan button breaking out of its top. */
@Composable
private fun CavBottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val select = { tab: Tab ->
        if (tab != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onSelect(tab)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
    ) {
        Surface(
            modifier = Modifier
                .padding(top = 22.dp)
                .fillMaxWidth()
                .height(72.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 12.dp,
            tonalElevation = 0.dp,
        ) {
            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                Tab.entries.forEach { tab ->
                    if (tab == Tab.Home) {
                        // Room for the Scan button, with its label under it.
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                stringResource(tab.label),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected == tab) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        BarItem(tab, selected == tab, onClick = { select(tab) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        ScanButton(
            selected = selected == Tab.Home,
            onClick = { select(Tab.Home) },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun BarItem(tab: Tab, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabColor",
    )
    val pill by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "tabPill",
    )
    val scale by animateFloatAsState(
        if (isSelected) 1.08f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tabScale",
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .clip(CircleShape)
                .background(pill)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp).scale(scale))
        }
        Spacer(Modifier.height(2.dp))
        Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun ScanButton(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        if (selected) 1.06f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scanScale",
    )
    Box(
        modifier = modifier
            .scale(scale)
            .size(68.dp)
            .shadow(14.dp, CircleShape, ambientColor = MaterialTheme.cav.calories, spotColor = MaterialTheme.cav.calories)
            .clip(CircleShape)
            .background(MaterialTheme.cav.scanGradient)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.CameraAlt,
            contentDescription = stringResource(R.string.tab_home),
            tint = Color.White,
            modifier = Modifier.size(30.dp),
        )
    }
}
