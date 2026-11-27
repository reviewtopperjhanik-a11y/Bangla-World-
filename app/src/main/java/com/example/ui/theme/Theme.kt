package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BanglaDarkColorScheme =
  darkColorScheme(
    primary = BanglaEmerald,
    onPrimary = Color.White,
    primaryContainer = BanglaEmeraldDeep,
    onPrimaryContainer = HudTextPrimary,
    secondary = BanglaGold,
    onSecondary = Color(0xFF1A1400),
    tertiary = BanglaCrimson,
    onTertiary = Color.White,
    background = Color(0xFF0A110E),
    onBackground = HudTextPrimary,
    surface = HudSurfaceElevated,
    onSurface = HudTextPrimary,
    surfaceVariant = Color(0xFF1E2D26),
    onSurfaceVariant = HudTextSecondary,
    outline = HudBorder,
  )

@Composable
fun BanglaWorldTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = BanglaDarkColorScheme,
    typography = BanglaTypography,
    content = content,
  )
}
