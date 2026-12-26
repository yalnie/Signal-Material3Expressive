package org.signal.expressive.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** User-selectable theme mode, persisted through [org.signal.expressive.PlatformSettings]. */
enum class ThemeMode(val storageKey: String, val label: String) {
    System("system", "System"),
    Light("light", "Light"),
    Dark("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: System
    }
}

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/**
 * Signal's Material 3 Expressive theme, built following
 * https://m3.material.io/blog/building-with-m3-expressive:
 *
 *  * [MaterialExpressiveTheme] enables the expressive defaults for every component.
 *  * [MotionScheme.expressive] wires springy spatial motion into buttons, chips and sheets.
 *  * [SignalExpressiveShapes] adds the new shape steps used by morphing buttons and cards.
 *  * [SignalExpressiveTypography] exposes the emphasized type styles.
 */
@Composable
fun SignalExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentColor = AccentColor.Signal,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(darkTheme, accent) {
        if (darkTheme) signalDarkColorScheme(accent) else signalLightColorScheme(accent)
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = SignalExpressiveShapes,
        typography = SignalExpressiveTypography,
        content = content
    )
}
