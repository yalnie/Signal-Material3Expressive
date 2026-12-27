@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package org.signal.core.ui.compose.theme

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.material.color.DynamicColors
import org.signal.core.ui.CoreUiDependencies
import org.signal.core.ui.compose.ProvideIncognitoKeyboard

/**
 * Headings and labels hyphenate a word too long for its line, rather than breaking it at an arbitrary letter. This also
 * lets lines break at a hyphen already in the text, which they otherwise don't. Body text is left alone.
 */
private val typography = Typography().run {
  copy(
    displayLarge = displayLarge.copy(hyphens = Hyphens.Auto),
    displayMedium = displayMedium.copy(hyphens = Hyphens.Auto),
    displaySmall = displaySmall.copy(hyphens = Hyphens.Auto),
    headlineLarge = headlineLarge.copy(
      fontSize = 32.sp,
      lineHeight = 40.sp,
      letterSpacing = 0.sp,
      fontWeight = FontWeight.SemiBold,
      hyphens = Hyphens.Auto
    ),
    headlineMedium = headlineMedium.copy(
      fontSize = 28.sp,
      lineHeight = 36.sp,
      letterSpacing = 0.sp,
      fontWeight = FontWeight.SemiBold,
      hyphens = Hyphens.Auto
    ),
    headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold, hyphens = Hyphens.Auto),
    titleLarge = titleLarge.copy(
      fontSize = 22.sp,
      lineHeight = 28.sp,
      letterSpacing = 0.sp,
      fontWeight = FontWeight.SemiBold,
      hyphens = Hyphens.Auto
    ),
    titleMedium = titleMedium.copy(
      fontSize = 18.sp,
      lineHeight = 24.sp,
      letterSpacing = 0.0125.sp,
      fontFamily = FontFamily.SansSerif,
      fontStyle = FontStyle.Normal,
      fontWeight = FontWeight.SemiBold,
      hyphens = Hyphens.Auto
    ),
    titleSmall = titleSmall.copy(
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = 0.0125.sp,
      fontWeight = FontWeight.SemiBold,
      hyphens = Hyphens.Auto
    ),
    bodyLarge = bodyLarge.copy(
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = 0.0125.sp
    ),
    bodyMedium = bodyMedium.copy(
      fontSize = 14.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.0107.sp
    ),
    bodySmall = bodySmall.copy(
      fontSize = 13.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.0192.sp
    ),
    labelLarge = labelLarge.copy(
      fontSize = 14.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.0107.sp,
      fontWeight = FontWeight.Medium,
      hyphens = Hyphens.Auto
    ),
    labelMedium = labelMedium.copy(
      fontSize = 13.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.0192.sp,
      fontWeight = FontWeight.Medium,
      hyphens = Hyphens.Auto
    ),
    labelSmall = labelSmall.copy(
      fontSize = 12.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.025.sp,
      hyphens = Hyphens.Auto
    )
  )
}

/**
 * Material 3 Expressive shape scale (https://m3.material.io/blog/building-with-m3-expressive).
 * Adds the `largeIncreased`, `extraLargeIncreased` and `extraExtraLarge` steps used by the
 * morphing buttons, chips and sheets.
 */
private val expressiveShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
  largeIncreased = RoundedCornerShape(20.dp),
  extraLargeIncreased = RoundedCornerShape(28.dp),
  extraExtraLarge = RoundedCornerShape(40.dp)
)

private val lightColorScheme = lightColorScheme(
  primary = Color(0xFF6750A4),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFFEADDFF),
  onPrimaryContainer = Color(0xFF4F378B),
  inversePrimary = Color(0xFFD0BCFF),
  secondary = Color(0xFF625B71),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFE8DEF8),
  onSecondaryContainer = Color(0xFF4A4458),
  tertiary = Color(0xFF7D5260),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFFFFD8E4),
  onTertiaryContainer = Color(0xFF633B48),
  background = Color(0xFFFEF7FF),
  onBackground = Color(0xFF1D1B20),
  surface = Color(0xFFFEF7FF),
  onSurface = Color(0xFF1D1B20),
  surfaceVariant = Color(0xFFE7E0EC),
  onSurfaceVariant = Color(0xFF49454F),
  inverseSurface = Color(0xFF322F35),
  inverseOnSurface = Color(0xFFF5EFF7),
  error = Color(0xFFB3261E),
  onError = Color(0xFFFFFFFF),
  errorContainer = Color(0xFFF9DEDC),
  onErrorContainer = Color(0xFF8C1D18),
  outline = Color(0xFF79747E),
  outlineVariant = Color(0xFFCAC4D0),
  scrim = Color(0xFF000000),
  surfaceDim = Color(0xFFDED8E1),
  surfaceBright = Color(0xFFFEF7FF),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF7F2FA),
  surfaceContainer = Color(0xFFF3EDF7),
  surfaceContainerHigh = Color(0xFFECE6F0),
  surfaceContainerHighest = Color(0xFFE6E0E9),
  primaryFixed = Color(0xFFEADDFF),
  primaryFixedDim = Color(0xFFD0BCFF),
  onPrimaryFixed = Color(0xFF21005D),
  onPrimaryFixedVariant = Color(0xFF4F378B),
  secondaryFixed = Color(0xFFE8DEF8),
  secondaryFixedDim = Color(0xFFCCC2DC),
  onSecondaryFixed = Color(0xFF1D192B),
  onSecondaryFixedVariant = Color(0xFF4A4458),
  tertiaryFixed = Color(0xFFFFD8E4),
  tertiaryFixedDim = Color(0xFFEFB8C8),
  onTertiaryFixed = Color(0xFF31111D),
  onTertiaryFixedVariant = Color(0xFF633B48),
)

private val lightExtendedColors = ExtendedColors(
  neutralSurface = Color(0x99FFFFFF),
  neutralFill = Color(0x1A000000),
  colorOnCustom = Color(0xFFFFFFFF),
  colorOnCustomVariant = Color(0xB3FFFFFF),
  colorSecondaryContainer1 = Color(0xFFF7F2FA),
  colorSurface1 = Color(0xFFF7F2FA),
  colorSurface2 = Color(0xFFF3EDF7),
  colorSurface3 = Color(0xFFECE6F0),
  colorSurface4 = Color(0xFFE6E0E9),
  colorSurface5 = Color(0xFFDED8E1),
  colorSurfaceVariantFill = Color(0xCCFFFFFF),
  colorTransparent1 = Color(0x14FFFFFF),
  colorTransparent2 = Color(0x29FFFFFF),
  colorTransparent3 = Color(0x8FFFFFFF),
  colorTransparent4 = Color(0xB8FFFFFF),
  colorTransparent5 = Color(0xF5FFFFFF),
  colorNeutral = Color(0xFFFFFFFF),
  colorNeutralVariant = Color(0xB8FFFFFF),
  colorTransparentInverse1 = Color(0x0A000000),
  colorTransparentInverse2 = Color(0x14000000),
  colorTransparentInverse3 = Color(0x66000000),
  colorTransparentInverse4 = Color(0xB8000000),
  colorTransparentInverse5 = Color(0xE0000000),
  colorNeutralInverse = Color(0xFF121212),
  colorNeutralVariantInverse = Color(0xFF5C5C5C),
  colorWarning = Color(0x1FB44828),
  colorOnWarning = Color(0xFFB44828),
  colorAlert = Color(0xFFEF5350),
  colorAlertDisabled = Color(0x80EF5350)
)

private val darkExtendedColors = ExtendedColors(
  neutralSurface = Color(0x14FFFFFF),
  neutralFill = Color(0x33FFFFFF),
  colorOnCustom = Color(0xFFFFFFFF),
  colorOnCustomVariant = Color(0x18FFFFFF),
  colorSecondaryContainer1 = Color(0xFF36343B),
  colorSurface1 = Color(0xFF1D1B20),
  colorSurface2 = Color(0xFF211F26),
  colorSurface3 = Color(0xFF2B2930),
  colorSurface4 = Color(0xFF36343B),
  colorSurface5 = Color(0xFF3B383E),
  colorSurfaceVariantFill = Color(0x33FFFFFF),
  colorTransparent1 = Color(0x0AFFFFFF),
  colorTransparent2 = Color(0x1FFFFFFF),
  colorTransparent3 = Color(0x29FFFFFF),
  colorTransparent4 = Color(0x7AFFFFFF),
  colorTransparent5 = Color(0xB8FFFFFF),
  colorNeutral = Color(0xFF121212),
  colorNeutralVariant = Color(0xFF5C5C5C),
  colorTransparentInverse1 = Color(0x0A000000),
  colorTransparentInverse2 = Color(0x14000000),
  colorTransparentInverse3 = Color(0x29000000),
  colorTransparentInverse4 = Color(0xB8000000),
  colorTransparentInverse5 = Color(0xF5000000),
  colorNeutralInverse = Color(0xE0FFFFFF),
  colorNeutralVariantInverse = Color(0xA3FFFFFF),
  colorWarning = Color(0x1FEB977D),
  colorOnWarning = Color(0xFFEB977D),
  colorAlert = Color(0xFFF44336),
  colorAlertDisabled = Color(0x80F44336)
)

private val darkColorScheme = darkColorScheme(
  primary = Color(0xFFD0BCFF),
  onPrimary = Color(0xFF381E72),
  primaryContainer = Color(0xFF4F378B),
  onPrimaryContainer = Color(0xFFEADDFF),
  inversePrimary = Color(0xFF6750A4),
  secondary = Color(0xFFCCC2DC),
  onSecondary = Color(0xFF332D41),
  secondaryContainer = Color(0xFF4A4458),
  onSecondaryContainer = Color(0xFFE8DEF8),
  tertiary = Color(0xFFEFB8C8),
  onTertiary = Color(0xFF492532),
  tertiaryContainer = Color(0xFF633B48),
  onTertiaryContainer = Color(0xFFFFD8E4),
  background = Color(0xFF141218),
  onBackground = Color(0xFFE6E0E9),
  surface = Color(0xFF141218),
  onSurface = Color(0xFFE6E0E9),
  surfaceVariant = Color(0xFF49454F),
  onSurfaceVariant = Color(0xFFCAC4D0),
  inverseSurface = Color(0xFFE6E0E9),
  inverseOnSurface = Color(0xFF322F35),
  error = Color(0xFFF2B8B5),
  onError = Color(0xFF601410),
  errorContainer = Color(0xFF8C1D18),
  onErrorContainer = Color(0xFFF9DEDC),
  outline = Color(0xFF938F99),
  outlineVariant = Color(0xFF49454F),
  scrim = Color(0xFF000000),
  surfaceDim = Color(0xFF141218),
  surfaceBright = Color(0xFF3B383E),
  surfaceContainerLowest = Color(0xFF0F0D13),
  surfaceContainerLow = Color(0xFF1D1B20),
  surfaceContainer = Color(0xFF211F26),
  surfaceContainerHigh = Color(0xFF2B2930),
  surfaceContainerHighest = Color(0xFF36343B),
  primaryFixed = Color(0xFFEADDFF),
  primaryFixedDim = Color(0xFFD0BCFF),
  onPrimaryFixed = Color(0xFF21005D),
  onPrimaryFixedVariant = Color(0xFF4F378B),
  secondaryFixed = Color(0xFFE8DEF8),
  secondaryFixedDim = Color(0xFFCCC2DC),
  onSecondaryFixed = Color(0xFF1D192B),
  onSecondaryFixedVariant = Color(0xFF4A4458),
  tertiaryFixed = Color(0xFFFFD8E4),
  tertiaryFixedDim = Color(0xFFEFB8C8),
  onTertiaryFixed = Color(0xFF31111D),
  onTertiaryFixedVariant = Color(0xFF633B48),
)

private fun snackbarColorsFor(colorScheme: ColorScheme, isDarkMode: Boolean): SnackbarColors {
  return if (isDarkMode) {
    SnackbarColors(
      color = colorScheme.surfaceVariant,
      contentColor = colorScheme.onSurfaceVariant,
      actionColor = colorScheme.primary,
      actionContentColor = colorScheme.primary,
      dismissActionContentColor = colorScheme.onSurfaceVariant
    )
  } else {
    SnackbarColors(
      color = colorScheme.inverseSurface,
      contentColor = colorScheme.inverseOnSurface,
      actionColor = colorScheme.inversePrimary,
      actionContentColor = colorScheme.inversePrimary,
      dismissActionContentColor = colorScheme.inverseOnSurface
    )
  }
}

private fun extendedColorsFor(colorScheme: ColorScheme, isDarkMode: Boolean): ExtendedColors {
  val base = if (isDarkMode) darkExtendedColors else lightExtendedColors

  return base.copy(
    colorSecondaryContainer1 = if (isDarkMode) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainerLow,
    colorSurface1 = colorScheme.surfaceContainerLow,
    colorSurface2 = colorScheme.surfaceContainer,
    colorSurface3 = colorScheme.surfaceContainerHigh,
    colorSurface4 = colorScheme.surfaceContainerHighest,
    colorSurface5 = if (isDarkMode) colorScheme.surfaceBright else colorScheme.surfaceDim,
    colorSurfaceVariantFill = if (isDarkMode) colorScheme.onSurface.copy(alpha = 0.2f) else colorScheme.surface.copy(alpha = 0.8f)
  )
}

@Composable
fun SignalTheme(
  isDarkMode: Boolean = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES,
  incognitoKeyboardEnabled: Boolean = CoreUiDependencies.isIncognitoKeyboardEnabled,
  content: @Composable () -> Unit
) {
  val context = LocalContext.current
  val dynamicColorsEnabled by CoreUiDependencies.dynamicColorsEnabled.collectAsState()
  val colorScheme = remember(isDarkMode, dynamicColorsEnabled, context) {
    if (dynamicColorsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && DynamicColors.isDynamicColorAvailable()) {
      if (isDarkMode) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
      if (isDarkMode) darkColorScheme else lightColorScheme
    }
  }
  val extendedColors = extendedColorsFor(colorScheme, isDarkMode)
  val snackbarColors = snackbarColorsFor(colorScheme, isDarkMode)

  ProvideIncognitoKeyboard(enabled = incognitoKeyboardEnabled) {
    CompositionLocalProvider(LocalExtendedColors provides extendedColors, LocalSnackbarColors provides snackbarColors) {
      MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = expressiveShapes,
        typography = typography,
        content = content
      )
    }
  }
}

/**
 * Applies the light color scheme to [content] regardless of the ambient theme, leaving typography and shapes untouched.
 */
@Composable
fun ForceLightColors(content: @Composable () -> Unit) {
  CompositionLocalProvider(LocalExtendedColors provides lightExtendedColors) {
    MaterialExpressiveTheme(
      colorScheme = lightColorScheme,
      motionScheme = MotionScheme.expressive(),
      shapes = MaterialTheme.shapes,
      typography = MaterialTheme.typography,
      content = content
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun TypographyPreview() {
  SignalTheme(
    isDarkMode = false,
    incognitoKeyboardEnabled = false
  ) {
    Column {
      Text(
        text = "Headline Small",
        style = MaterialTheme.typography.headlineLarge
      )
      Text(
        text = "Headline Small",
        style = MaterialTheme.typography.headlineMedium
      )
      Text(
        text = "Headline Small",
        style = MaterialTheme.typography.headlineSmall
      )
      Text(
        text = "Title Large",
        style = MaterialTheme.typography.titleLarge
      )
      Text(
        text = "Title Medium",
        style = MaterialTheme.typography.titleMedium
      )
      Text(
        text = "Title Small",
        style = MaterialTheme.typography.titleSmall
      )
      Text(
        text = "Body Large",
        style = MaterialTheme.typography.bodyLarge
      )
      Text(
        text = "Body Medium",
        style = MaterialTheme.typography.bodyMedium
      )
      Text(
        text = "Body Small",
        style = MaterialTheme.typography.bodySmall
      )
      Text(
        text = "Label Large",
        style = MaterialTheme.typography.labelLarge
      )
      Text(
        text = "Label Medium",
        style = MaterialTheme.typography.labelMedium
      )
      Text(
        text = "Label Small",
        style = MaterialTheme.typography.labelSmall
      )
    }
  }
}

object SignalTheme {
  val colors: ExtendedColors
    @Composable
    get() = LocalExtendedColors.current
}
