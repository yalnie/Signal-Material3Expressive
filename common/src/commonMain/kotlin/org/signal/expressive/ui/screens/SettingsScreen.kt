@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.signal.expressive.Platform
import org.signal.expressive.PlatformSettings
import org.signal.expressive.SIGNAL_VERSION
import org.signal.expressive.notifications.PlatformNotifications
import org.signal.expressive.data.AccountKeys
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_shield_24
import org.signal.expressive.resources.ic_outline_add_photo_alternate_24
import org.signal.expressive.resources.ic_outline_alternate_email_24
import org.signal.expressive.resources.ic_outline_auto_awesome_24
import org.signal.expressive.resources.ic_outline_campaign_24
import org.signal.expressive.resources.ic_outline_chat_bubble_24
import org.signal.expressive.resources.ic_outline_done_all_24
import org.signal.expressive.resources.ic_outline_folder_24
import org.signal.expressive.resources.ic_outline_help_24
import org.signal.expressive.resources.ic_outline_info_24
import org.signal.expressive.resources.ic_outline_key_24
import org.signal.expressive.resources.ic_outline_login_24
import org.signal.expressive.resources.ic_outline_mark_chat_unread_24
import org.signal.expressive.resources.ic_outline_notifications_24
import org.signal.expressive.resources.ic_outline_palette_24
import org.signal.expressive.ui.components.SectionHeader
import org.signal.expressive.ui.components.SettingsRow
import org.signal.expressive.ui.components.SignalAvatar
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalSwitchRow
import org.signal.expressive.ui.components.SignalTopBar
import org.signal.expressive.ui.theme.AccentColor

@Composable
fun SettingsScreen(
    accountKeys: AccountKeys,
    accent: AccentColor,
    onOpenAppearance: () -> Unit,
    onOpenAccountKeys: () -> Unit,
    onOpenRegistration: () -> Unit,
    onOpenShowcase: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenStickerTools: () -> Unit,
    onSendTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    var notificationsEnabled by remember { mutableStateOf(PlatformSettings.getBoolean("notifications", true)) }
    var unreadReminders by remember { mutableStateOf(PlatformSettings.getBoolean("unread_reminders", true)) }
    var readReceipts by remember { mutableStateOf(PlatformSettings.getBoolean("read_receipts", true)) }
    var typingIndicators by remember { mutableStateOf(PlatformSettings.getBoolean("typing_indicators", true)) }

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Settings",
            subtitle = "${Platform.name} \u2022 Signal $SIGNAL_VERSION"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                ProfileCard(accountKeys, accent)
            }

            item { SectionHeader("Account") }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_alternate_email_24,
                    title = "Profile",
                    subtitle = "Name, username and about",
                    onClick = {}
                )
            }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_key_24,
                    title = "Account keys",
                    subtitle = "Account ID, recovery key and username",
                    onClick = onOpenAccountKeys
                )
            }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_login_24,
                    title = "Create account on this device",
                    subtitle = "Register a new account on this device",
                    onClick = onOpenRegistration
                )
            }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_add_photo_alternate_24,
                    title = "Sticker Tools",
                    subtitle = "Create, install and share sticker packs",
                    onClick = onOpenStickerTools
                )
            }

            item { SectionHeader("Appearance & chats") }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_palette_24,
                    title = "Appearance",
                    subtitle = "Theme, accent color and app shapes",
                    onClick = onOpenAppearance
                )
            }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_folder_24,
                    title = "Chat folders",
                    subtitle = "Organize chats into folders",
                    onClick = onOpenFolders
                )
            }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_auto_awesome_24,
                    title = "Component gallery",
                    subtitle = "Buttons, toggles, progress and shapes",
                    onClick = onOpenShowcase
                )
            }

            item { SectionHeader("Notifications") }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        SignalSwitchRow(
                            title = "Notifications",
                            subtitle = "Alerts for new messages and calls",
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                PlatformSettings.putBoolean("notifications", it)
                            },
                            icon = Res.drawable.ic_outline_notifications_24
                        )
                        SignalSwitchRow(
                            title = "Unread reminders",
                            subtitle = "Get a nudge for chats with unread messages",
                            checked = unreadReminders,
                            onCheckedChange = {
                                unreadReminders = it
                                PlatformSettings.putBoolean("unread_reminders", it)
                            },
                            icon = Res.drawable.ic_outline_mark_chat_unread_24
                        )
                        SettingsRow(
                            icon = Res.drawable.ic_outline_campaign_24,
                            title = "Send test notification",
                            subtitle = if (PlatformNotifications.isSupported) {
                                "Show a sample notification on this device"
                            } else {
                                "Notifications are not supported on ${Platform.name}"
                            },
                            onClick = onSendTestNotification
                        )
                    }
                }
            }

            item { SectionHeader("Privacy") }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        SignalSwitchRow(
                            title = "Read receipts",
                            subtitle = "Let others know when you've read their messages",
                            checked = readReceipts,
                            onCheckedChange = {
                                readReceipts = it
                                PlatformSettings.putBoolean("read_receipts", it)
                            },
                            icon = Res.drawable.ic_outline_done_all_24
                        )
                        SignalSwitchRow(
                            title = "Typing indicators",
                            subtitle = "Share when you're typing a message",
                            checked = typingIndicators,
                            onCheckedChange = {
                                typingIndicators = it
                                PlatformSettings.putBoolean("typing_indicators", it)
                            },
                            icon = Res.drawable.ic_outline_chat_bubble_24
                        )
                    }
                }
            }

            item { SectionHeader("About") }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_info_24,
                    title = "About Signal",
                    subtitle = "Version ${Platform.appVersion} for ${Platform.name}",
                    onClick = {}
                )
            }
            item {
                SettingsRow(
                    icon = Res.drawable.ic_outline_help_24,
                    title = "Help",
                    subtitle = "Support and community",
                    onClick = {}
                )
            }
        }
    }
}

@Composable
private fun ProfileCard(accountKeys: AccountKeys, accent: AccentColor) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SignalAvatar(name = "You", colorSeed = 1, size = 60.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "You", style = MaterialTheme.typography.titleLargeEmphasized)
                Text(
                    text = "@${accountKeys.username}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    SignalIcon(
                        image = Res.drawable.ic_baseline_shield_24,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "End-to-end encrypted \u2022 ${accent.label}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = Res.drawable.ic_baseline_shield_24,
                    contentDescription = "Verified",
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
