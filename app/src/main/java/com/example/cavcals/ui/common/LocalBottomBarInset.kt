package com.example.cavcals.ui.common

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Height of the floating bottom bar. Screens scroll behind the bar, so they add this to the
 * bottom of their content padding to keep the last item reachable.
 */
val LocalBottomBarInset = compositionLocalOf { 0.dp }
