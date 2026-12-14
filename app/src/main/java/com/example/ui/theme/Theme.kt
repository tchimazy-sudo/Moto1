package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StudioDarkColorScheme =
  darkColorScheme(
    primary = StudioTeal,
    onPrimary = Color(0xFF06201C),
    secondary = StudioYellow,
    onSecondary = Color(0xFF1F1A00),
    tertiary = StudioBlue,
    background = StudioBg,
    onBackground = StudioText,
    surface = StudioBar,
    onSurface = StudioText,
    surfaceVariant = StudioPanel,
    onSurfaceVariant = StudioMuted,
    outline = StudioBorder,
    error = StudioRed,
  )

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = StudioDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
