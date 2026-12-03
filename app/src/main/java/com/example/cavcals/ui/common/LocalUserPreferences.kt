package com.example.cavcals.ui.common

import androidx.compose.runtime.compositionLocalOf
import com.example.cavcals.data.UserPreferences

/**
 * The current DataStore settings for any composable that formats numbers (units) or shows goals.
 *
 * A CompositionLocal is set once near the top of the tree (MainActivity) and read anywhere below
 * with `LocalUserPreferences.current`, so screens don't have to pass units through every function.
 * Analogy: it's the thermostat setting for the whole house rather than a dial in every room.
 */
val LocalUserPreferences = compositionLocalOf { UserPreferences() }
