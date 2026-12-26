package org.signal.expressive.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

/**
 * Material 3 Expressive type scale. The default [Typography] already carries the expressive
 * emphasized variants (`headlineSmallEmphasized`, `titleLargeEmphasized`, ...) which the shared
 * UI uses for titles, primary buttons and hero numerals.
 */
val SignalExpressiveTypography: Typography = Typography(fontFamily = FontFamily.SansSerif)
