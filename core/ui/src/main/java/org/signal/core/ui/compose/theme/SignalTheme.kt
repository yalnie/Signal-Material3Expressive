@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package org.signal.core.ui.compose.theme

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
  primary = Color(0xFF3C5CAA),
  onPrimary = Color(0xFFF9F8FF),
  primaryContainer = Color(0xFFAABFFF),
  onPrimaryContainer = Color(0xFF103785),
  inversePrimary = Color(0xFF85A3F7),
  secondary = Color(0xFF3D675A),
  onSecondary = Color(0xFFE4FFF3),
  secondaryContainer = Color(0xFFCCFBE9),
  onSecondaryContainer = Color(0xFF386255),
  tertiary = Color(0xFF006D51),
  onTertiary = Color(0xFFE5FFF1),
  tertiaryContainer = Color(0xFF8AFED2),
  onTertiaryContainer = Color(0xFF006148),
  background = Color(0xFFFAF8FF),
  onBackground = Color(0xFF233156),
  surface = Color(0xFFFAF8FF),
  onSurface = Color(0xFF233156),
  surfaceVariant = Color(0xFFDAE2FF),
  onSurfaceVariant = Color(0xFF505E86),
  inverseSurface = Color(0xFF060D20),
  inverseOnSurface = Color(0xFF959CB5),
  error = Color(0xFFAC3434),
  onError = Color(0xFFFFF7F6),
  errorContainer = Color(0xFFF56965),
  onErrorContainer = Color(0xFF65000B),
  outline = Color(0xFF6C7AA3),
  outlineVariant = Color(0xFFA3B1DE),
  scrim = Color(0xFF000000),
  surfaceDim = Color(0xFFCED9FF),
  surfaceBright = Color(0xFFFAF8FF),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF2F3FF),
  surfaceContainer = Color(0xFFEAEDFF),
  surfaceContainerHigh = Color(0xFFE2E7FF),
  surfaceContainerHighest = Color(0xFFDAE2FF),
  primaryFixed = Color(0xFFAABFFF),
  primaryFixedDim = Color(0xFF96B1FF),
  onPrimaryFixed = Color(0xFF002362),
  onPrimaryFixedVariant = Color(0xFF1E418E),
  secondaryFixed = Color(0xFFCCFBE9),
  secondaryFixedDim = Color(0xFFBEECDB),
  onSecondaryFixed = Color(0xFF254F43),
  onSecondaryFixedVariant = Color(0xFF426C5F),
  tertiaryFixed = Color(0xFF8AFED2),
  tertiaryFixedDim = Color(0xFF7BEFC4),
  onTertiaryFixed = Color(0xFF004D38),
  onTertiaryFixedVariant = Color(0xFF006D51),
)

private val lightExtendedColors = ExtendedColors(
  neutralSurface = Color(0x99FFFFFF),
  neutralFill = Color(0x1A000000),
  colorOnCustom = Color(0xFFFFFFFF),
  colorOnCustomVariant = Color(0xB3FFFFFF),
  colorSecondaryContainer1 = Color(0xFFF2F3FF),
  colorSurface1 = Color(0xFFF2F3FF),
  colorSurface2 = Color(0xFFEAEDFF),
  colorSurface3 = Color(0xFFE2E7FF),
  colorSurface4 = Color(0xFFDAE2FF),
  colorSurface5 = Color(0xFFCED9FF),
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
  colorSecondaryContainer1 = Color(0xFF1B253F),
  colorSurface1 = Color(0xFF0D1323),
  colorSurface2 = Color(0xFF12192D),
  colorSurface3 = Color(0xFF161F36),
  colorSurface4 = Color(0xFF1B253F),
  colorSurface5 = Color(0xFF202B49),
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
  primary = Color(0xFFBECEFF),
  onPrimary = Color(0xFF304477),
  primaryContainer = Color(0xFFACBFFB),
  onPrimaryContainer = Color(0xFF263A6D),
  inversePrimary = Color(0xFF4A5D92),
  secondary = Color(0xFFB2CCC2),
  onSecondary = Color(0xFF2D453D),
  secondaryContainer = Color(0xFF122A23),
  onSecondaryContainer = Color(0xFF90AA9F),
  tertiary = Color(0xFFDAFFEC),
  onTertiary = Color(0xFF006B4F),
  tertiaryContainer = Color(0xFF8AFED2),
  onTertiaryContainer = Color(0xFF006148),
  background = Color(0xFF090E1B),
  onBackground = Color(0xFFDEE4FF),
  surface = Color(0xFF090E1B),
  onSurface = Color(0xFFDEE4FF),
  surfaceVariant = Color(0xFF1B253F),
  onSurfaceVariant = Color(0xFFA1AACB),
  inverseSurface = Color(0xFFFAF8FF),
  inverseOnSurface = Color(0xFF505565),
  error = Color(0xFFFF716C),
  onError = Color(0xFF490006),
  errorContainer = Color(0xFF8A1A1E),
  onErrorContainer = Color(0xFFFF9993),
  outline = Color(0xFF6B7593),
  outlineVariant = Color(0xFF3E4763),
  scrim = Color(0xFF000000),
  surfaceDim = Color(0xFF090E1B),
  surfaceBright = Color(0xFF202B49),
  surfaceContainerLowest = Color(0xFF000000),
  surfaceContainerLow = Color(0xFF0D1323),
  surfaceContainer = Color(0xFF12192D),
  surfaceContainerHigh = Color(0xFF161F36),
  surfaceContainerHighest = Color(0xFF1B253F),
  primaryFixed = Color(0xFFACBFFB),
  primaryFixedDim = Color(0xFF9EB2ED),
  onPrimaryFixed = Color(0xFF0D2557),
  onPrimaryFixedVariant = Color(0xFF2F4377),
  secondaryFixed = Color(0xFFDCF7EB),
  secondaryFixedDim = Color(0xFFCEE9DD),
  onSecondaryFixed = Color(0xFF354D45),
  onSecondaryFixedVariant = Color(0xFF516961),
  tertiaryFixed = Color(0xFF8AFED2),
  tertiaryFixedDim = Color(0xFF7BEFC4),
  onTertiaryFixed = Color(0xFF004D38),
  onTertiaryFixedVariant = Color(0xFF006D51),
)

private val lightSnackbarColors = SnackbarColors(
  color = darkColorScheme.surface,
  contentColor = darkColorScheme.onSurface,
  actionColor = darkColorScheme.primary,
  actionContentColor = darkColorScheme.primary,
  dismissActionContentColor = darkColorScheme.onSurface
)

private val darkSnackbarColors = SnackbarColors(
  color = darkColorScheme.surfaceVariant,
  contentColor = darkColorScheme.onSurfaceVariant,
  actionColor = darkColorScheme.primary,
  actionContentColor = darkColorScheme.primary,
  dismissActionContentColor = darkColorScheme.onSurfaceVariant
)

@Composable
fun SignalTheme(
  isDarkMode: Boolean = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES,
  incognitoKeyboardEnabled: Boolean = CoreUiDependencies.isIncognitoKeyboardEnabled,
  content: @Composable () -> Unit
) {
  val extendedColors = if (isDarkMode) darkExtendedColors else lightExtendedColors
  val snackbarColors = if (isDarkMode) darkSnackbarColors else lightSnackbarColors

  ProvideIncognitoKeyboard(enabled = incognitoKeyboardEnabled) {
    CompositionLocalProvider(LocalExtendedColors provides extendedColors, LocalSnackbarColors provides snackbarColors) {
      MaterialExpressiveTheme(
        colorScheme = if (isDarkMode) darkColorScheme else lightColorScheme,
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
