package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

import androidx.compose.material3.lightColorScheme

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
    surfaceVariant = StudioPanelDark,
    onSurfaceVariant = StudioMuted,
    outline = StudioBorder,
    error = StudioRed,
  )

private val StudioLightColorScheme =
  lightColorScheme(
    primary = StudioTeal,
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFD97706),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = StudioBlue,
    background = StudioLightBg,
    onBackground = StudioLightText,
    surface = StudioLightPanel,
    onSurface = StudioLightText,
    surfaceVariant = StudioLightElevated,
    onSurfaceVariant = StudioLightMuted,
    outline = StudioLightBorder,
    error = StudioRed,
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme,
    typography = Typography,
    content = content,
  )
}
