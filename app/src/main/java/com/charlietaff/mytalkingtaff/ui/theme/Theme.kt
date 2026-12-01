package com.charlietaff.mytalkingtaff.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object TaffColors {
    val Night = Color(0xFF0B1020)
    val Panel = Color(0xFF141B33)
    val PanelHigh = Color(0xFF1C2546)
    val Blue = Color(0xFF2E6BFF)
    val DeepBlue = Color(0xFF0B3BAA)
    val Fox = Color(0xFFF28C28)
    val Kali = Color(0xFF00FF88)
    val Gold = Color(0xFFFFC72C)
    val Danger = Color(0xFFFF4D5E)
    val Muted = Color(0xFF9AA6C7)
    val TerminalBg = Color(0xFF05080A)
}

private val scheme = darkColorScheme(
    primary = TaffColors.Blue,
    onPrimary = Color.White,
    secondary = TaffColors.Fox,
    onSecondary = Color.Black,
    tertiary = TaffColors.Kali,
    onTertiary = Color.Black,
    background = TaffColors.Night,
    onBackground = Color.White,
    surface = TaffColors.Panel,
    onSurface = Color.White,
    surfaceVariant = TaffColors.PanelHigh,
    onSurfaceVariant = TaffColors.Muted,
    surfaceContainer = TaffColors.Panel,
    surfaceContainerHigh = TaffColors.PanelHigh,
    error = TaffColors.Danger,
)

@Composable
fun TaffTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
