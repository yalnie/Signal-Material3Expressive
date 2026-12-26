@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_outline_brightness_auto_24
import org.signal.expressive.resources.ic_outline_check_24
import org.signal.expressive.resources.ic_outline_dark_mode_24
import org.signal.expressive.resources.ic_outline_light_mode_24
import org.signal.expressive.ui.components.SectionHeader
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalPrimaryButton
import org.signal.expressive.ui.components.SignalTogglePill
import org.signal.expressive.ui.components.SignalTopBar
import org.signal.expressive.ui.theme.AccentColor
import org.signal.expressive.ui.theme.ThemeMode

@Composable
fun AppearanceScreen(
    themeMode: ThemeMode,
    accent: AccentColor,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentColor) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Appearance",
            subtitle = "Theme, color and shapes",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Live preview card.
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Preview", style = MaterialTheme.typography.labelLargeEmphasized, color = MaterialTheme.colorScheme.primary)
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(
                            text = "Messages stay end-to-end encrypted.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Text(
                            text = "Try the animated buttons and chips.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    SignalPrimaryButton(text = "Primary button", onClick = {})
                }
            }

            SectionHeader("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    SignalTogglePill(
                        checked = themeMode == mode,
                        onCheckedChange = { onThemeModeChange(mode) },
                        label = mode.label,
                        icon = when (mode) {
                            ThemeMode.System -> Res.drawable.ic_outline_brightness_auto_24
                            ThemeMode.Light -> Res.drawable.ic_outline_light_mode_24
                            ThemeMode.Dark -> Res.drawable.ic_outline_dark_mode_24
                        }
                    )
                }
            }

            SectionHeader("Accent color")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AccentColor.entries.forEach { option ->
                    val selected = option == accent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { onAccentChange(option) },
                            shape = CircleShape,
                            color = option.primaryLight,
                            contentColor = option.onPrimaryLight,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (selected) {
                                    SignalIcon(
                                        image = Res.drawable.ic_outline_check_24,
                                        contentDescription = "Selected",
                                        modifier = Modifier.size(22.dp),
                                        tint = option.onPrimaryLight
                                    )
                                }
                            }
                        }
                        Text(
                            text = option.label.substringBefore(' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            SectionHeader("App shapes")
            Text(
                text = "Signal uses rounded, morphing shapes for avatars, empty states and section headers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(
                    MaterialShapes.Cookie9Sided,
                    MaterialShapes.Cookie12Sided,
                    MaterialShapes.Clover4Leaf,
                    MaterialShapes.Heart,
                    MaterialShapes.Burst,
                    MaterialShapes.Sunny
                ).forEach { polygon ->
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(polygon.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Motion scheme", style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        text = "Buttons, chips and navigation animate with spring-based motion, while colors change with fast fades.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
