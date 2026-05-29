package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
  primary = NeonCyan,
  secondary = NeonPink,
  tertiary = NeonAmber,
  background = DarkBg,
  surface = DarkSurface,
  onPrimary = Color.Black,
  onSecondary = Color.White,
  onTertiary = Color.Black,
  onBackground = TextPrimary,
  onSurface = TextPrimary,
  surfaceVariant = CardBg,
  onSurfaceVariant = TextSecondary,
  outline = CardBorder
)

private val LightColorScheme = lightColorScheme(
  primary = NeonCyan,
  secondary = NeonPink,
  tertiary = NeonAmber,
  background = Color(0xFFF5F6FA),
  surface = Color.White,
  onPrimary = Color.White,
  onSecondary = Color.White,
  onTertiary = Color.White,
  onBackground = Color(0xFF1E2030),
  onSurface = Color(0xFF1E2030)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme by default as per 'dark neon' specification
  dynamicColor: Boolean = false, // Disable dynamic colors by default to preserve the exact custom aesthetic requested
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}

