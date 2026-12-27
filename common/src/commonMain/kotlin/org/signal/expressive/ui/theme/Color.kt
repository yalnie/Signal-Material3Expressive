package org.signal.expressive.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Accent palettes available in Appearance settings. Each palette contributes the M3 Expressive
 * primary / tertiary roles while the neutral surfaces stay Signal-flavoured.
 */
enum class AccentColor(
    val storageKey: String,
    val label: String,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val tertiaryLight: Color,
    val onTertiaryLight: Color,
    val tertiaryContainerLight: Color,
    val onTertiaryContainerLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val tertiaryDark: Color,
    val onTertiaryDark: Color,
    val tertiaryContainerDark: Color,
    val onTertiaryContainerDark: Color
) {
    Signal(
        storageKey = "signal",
        label = "Signal Blue",
        primaryLight = Color(0xFF2C6BED),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFDCE1FF),
        onPrimaryContainerLight = Color(0xFF00164E),
        tertiaryLight = Color(0xFF00687A),
        onTertiaryLight = Color(0xFFFFFFFF),
        tertiaryContainerLight = Color(0xFFAEEFFF),
        onTertiaryContainerLight = Color(0xFF001F26),
        primaryDark = Color(0xFFB4C5FF),
        onPrimaryDark = Color(0xFF002B75),
        primaryContainerDark = Color(0xFF0B3E9E),
        onPrimaryContainerDark = Color(0xFFDCE1FF),
        tertiaryDark = Color(0xFF55D6F2),
        onTertiaryDark = Color(0xFF003641),
        tertiaryContainerDark = Color(0xFF004E5D),
        onTertiaryContainerDark = Color(0xFFAEEFFF)
    ),
    Violet(
        storageKey = "violet",
        label = "Violet",
        primaryLight = Color(0xFF6A4FA8),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFEADCFF),
        onPrimaryContainerLight = Color(0xFF25005A),
        tertiaryLight = Color(0xFF9A405C),
        onTertiaryLight = Color(0xFFFFFFFF),
        tertiaryContainerLight = Color(0xFFFFD9E1),
        onTertiaryContainerLight = Color(0xFF3E001A),
        primaryDark = Color(0xFFD3BBFF),
        onPrimaryDark = Color(0xFF3B1E77),
        primaryContainerDark = Color(0xFF52368F),
        onPrimaryContainerDark = Color(0xFFEADCFF),
        tertiaryDark = Color(0xFFFFB1C5),
        onTertiaryDark = Color(0xFF5E1130),
        tertiaryContainerDark = Color(0xFF7C2944),
        onTertiaryContainerDark = Color(0xFFFFD9E1)
    ),
    Forest(
        storageKey = "forest",
        label = "Forest",
        primaryLight = Color(0xFF006B57),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFF9FF2D9),
        onPrimaryContainerLight = Color(0xFF002019),
        tertiaryLight = Color(0xFF4C6549),
        onTertiaryLight = Color(0xFFFFFFFF),
        tertiaryContainerLight = Color(0xFFCDEBC7),
        onTertiaryContainerLight = Color(0xFF0A1F0B),
        primaryDark = Color(0xFF83D6BD),
        onPrimaryDark = Color(0xFF00382D),
        primaryContainerDark = Color(0xFF005142),
        onPrimaryContainerDark = Color(0xFF9FF2D9),
        tertiaryDark = Color(0xFFB2CFAC),
        onTertiaryDark = Color(0xFF1E351D),
        tertiaryContainerDark = Color(0xFF344C33),
        onTertiaryContainerDark = Color(0xFFCDEBC7)
    ),
    Coral(
        storageKey = "coral",
        label = "Coral",
        primaryLight = Color(0xFFA43A4C),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFDADF),
        onPrimaryContainerLight = Color(0xFF40000F),
        tertiaryLight = Color(0xFF765A2D),
        onTertiaryLight = Color(0xFFFFFFFF),
        tertiaryContainerLight = Color(0xFFFFDEA6),
        onTertiaryContainerLight = Color(0xFF281800),
        primaryDark = Color(0xFFFFB2BC),
        onPrimaryDark = Color(0xFF620D24),
        primaryContainerDark = Color(0xFF842235),
        onPrimaryContainerDark = Color(0xFFFFDADF),
        tertiaryDark = Color(0xFFE6C18A),
        onTertiaryDark = Color(0xFF432C04),
        tertiaryContainerDark = Color(0xFF5C4218),
        onTertiaryContainerDark = Color(0xFFFFDEA6)
    ),
    Amber(
        storageKey = "amber",
        label = "Amber",
        primaryLight = Color(0xFF745B00),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFE08B),
        onPrimaryContainerLight = Color(0xFF231B00),
        tertiaryLight = Color(0xFF37656E),
        onTertiaryLight = Color(0xFFFFFFFF),
        tertiaryContainerLight = Color(0xFFBEEAF5),
        onTertiaryContainerLight = Color(0xFF001F25),
        primaryDark = Color(0xFFEBC248),
        onPrimaryDark = Color(0xFF3D2F00),
        primaryContainerDark = Color(0xFF584400),
        onPrimaryContainerDark = Color(0xFFFFE08B),
        tertiaryDark = Color(0xFFA2CED9),
        onTertiaryDark = Color(0xFF02363F),
        tertiaryContainerDark = Color(0xFF1E4D56),
        onTertiaryContainerDark = Color(0xFFBEEAF5)
    );

    companion object {
        fun fromKey(key: String?): AccentColor = entries.firstOrNull { it.storageKey == key } ?: Signal
    }
}

private val LightBase: ColorScheme = lightColorScheme(
    primary = Color(0xFF2C6BED),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE1FF),
    onPrimaryContainer = Color(0xFF00164E),
    secondary = Color(0xFF5B5D72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF00687A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFAEEFFF),
    onTertiaryContainer = Color(0xFF001F26),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDFBFF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFDFBFF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    outline = Color(0xFF767680),
    outlineVariant = Color(0xFFC7C5D0),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF303036),
    inverseOnSurface = Color(0xFFF3EFF7),
    inversePrimary = Color(0xFFB4C5FF),
    surfaceDim = Color(0xFFDBD9E0),
    surfaceBright = Color(0xFFFDFBFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F3FA),
    surfaceContainer = Color(0xFFEFEDF4),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE4E1E9)
)

private val DarkBase: ColorScheme = darkColorScheme(
    primary = Color(0xFFB4C5FF),
    onPrimary = Color(0xFF002B75),
    primaryContainer = Color(0xFF0B3E9E),
    onPrimaryContainer = Color(0xFFDCE1FF),
    secondary = Color(0xFFC4C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF444559),
    onSecondaryContainer = Color(0xFFE0E1F9),
    tertiary = Color(0xFF55D6F2),
    onTertiary = Color(0xFF003641),
    tertiaryContainer = Color(0xFF004E5D),
    onTertiaryContainer = Color(0xFFAEEFFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121318),
    onBackground = Color(0xFFE4E1E9),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF46464F),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE4E1E9),
    inverseOnSurface = Color(0xFF303036),
    inversePrimary = Color(0xFF2C6BED),
    surfaceDim = Color(0xFF121318),
    surfaceBright = Color(0xFF38393F),
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1A1B21),
    surfaceContainer = Color(0xFF1E1F25),
    surfaceContainerHigh = Color(0xFF292A2F),
    surfaceContainerHighest = Color(0xFF34343A)
)

fun signalLightColorScheme(accent: AccentColor = AccentColor.Signal): ColorScheme = LightBase.copy(
    primary = accent.primaryLight,
    onPrimary = accent.onPrimaryLight,
    primaryContainer = accent.primaryContainerLight,
    onPrimaryContainer = accent.onPrimaryContainerLight,
    tertiary = accent.tertiaryLight,
    onTertiary = accent.onTertiaryLight,
    tertiaryContainer = accent.tertiaryContainerLight,
    onTertiaryContainer = accent.onTertiaryContainerLight,
    inversePrimary = accent.primaryDark
)

fun signalDarkColorScheme(accent: AccentColor = AccentColor.Signal): ColorScheme = DarkBase.copy(
    primary = accent.primaryDark,
    onPrimary = accent.onPrimaryDark,
    primaryContainer = accent.primaryContainerDark,
    onPrimaryContainer = accent.onPrimaryContainerDark,
    tertiary = accent.tertiaryDark,
    onTertiary = accent.onTertiaryDark,
    tertiaryContainer = accent.tertiaryContainerDark,
    onTertiaryContainer = accent.onTertiaryContainerDark,
    inversePrimary = accent.primaryLight
)

/** Avatar colors used across chat lists, conversation bubbles and profile headers. */
val AvatarColors: List<Pair<Color, Color>> = listOf(
    Color(0xFF2C58C3) to Color(0xFFDCE1FF),
    Color(0xFF8E3FA8) to Color(0xFFF6D9FF),
    Color(0xFF1B7A5A) to Color(0xFFB6F2D8),
    Color(0xFFB44B2F) to Color(0xFFFFDBD1),
    Color(0xFF8A6A00) to Color(0xFFFFE6A6),
    Color(0xFF00707A) to Color(0xFFB6EEF5),
    Color(0xFFA33B65) to Color(0xFFFFD8E5)
)
