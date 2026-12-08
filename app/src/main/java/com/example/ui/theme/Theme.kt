package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val OrbitColorScheme = darkColorScheme(
  primary = PureWhite,
  onPrimary = PureBlack,
  secondary = LightGray,
  onSecondary = PureBlack,
  tertiary = PureWhite,
  onTertiary = PureBlack,
  background = PureBlack,
  onBackground = PureWhite,
  surface = PureBlack,
  onSurface = PureWhite,
  surfaceVariant = DeepSurface,
  onSurfaceVariant = LightGray,
  outline = SubtleGray,
)

@Composable
fun OrbitTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = OrbitColorScheme,
    typography = OrbitTypography,
    content = content,
  )
}
