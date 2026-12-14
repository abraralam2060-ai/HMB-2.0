package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = EmeraldOnContainer,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = EmeraldContainer,
  tertiary = AmberContainer,
  onTertiary = AmberOnContainer,
  tertiaryContainer = Color(0xFF532B00),
  onTertiaryContainer = AmberContainer,
  error = DarkError,
  onError = CrimsonOnContainer,
  errorContainer = DarkErrorContainer,
  onErrorContainer = CrimsonContainer,
  background = DarkBackground,
  onBackground = DarkInk,
  surface = DarkSurface,
  onSurface = DarkInk,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkInkSecondary,
  outline = DarkOutline,
  outlineVariant = Color(0xFF23304A)
)

private val LightColorScheme = lightColorScheme(
  primary = CobaltPrimary,
  onPrimary = Color.White,
  primaryContainer = CobaltLight,
  onPrimaryContainer = CobaltOnLight,
  secondary = EmeraldSuccess,
  onSecondary = Color.White,
  secondaryContainer = EmeraldContainer,
  onSecondaryContainer = EmeraldOnContainer,
  tertiary = AmberWarning,
  onTertiary = Color.White,
  tertiaryContainer = AmberContainer,
  onTertiaryContainer = AmberOnContainer,
  error = CrimsonAccent,
  onError = Color.White,
  errorContainer = CrimsonContainer,
  onErrorContainer = CrimsonOnContainer,
  background = PaperBackground,
  onBackground = InkPrimary,
  surface = PaperSurface,
  onSurface = InkPrimary,
  surfaceVariant = PaperSurfaceVariant,
  onSurfaceVariant = InkSecondary,
  outline = PaperOutline,
  outlineVariant = PaperOutlineVariant
)

val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HandleMyBusinessTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content
  )
}
