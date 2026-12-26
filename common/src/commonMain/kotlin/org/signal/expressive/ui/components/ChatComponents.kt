@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, kotlin.time.ExperimentalTime::class)

package org.signal.expressive.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.signal.expressive.data.Conversation
import org.signal.expressive.data.Message
import org.signal.expressive.data.MessageStatus
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_push_pin_24
import org.signal.expressive.resources.ic_baseline_shield_24
import org.signal.expressive.resources.ic_outline_archive_24
import org.signal.expressive.resources.ic_outline_check_24
import org.signal.expressive.resources.ic_outline_delete_24
import org.signal.expressive.resources.ic_outline_done_all_24
import org.signal.expressive.resources.ic_outline_more_vert_24
import org.signal.expressive.resources.ic_outline_notifications_24
import org.signal.expressive.resources.ic_outline_notifications_off_24
import org.signal.expressive.resources.ic_outline_push_pin_24
import org.signal.expressive.resources.ic_outline_schedule_24
import org.signal.expressive.resources.ic_outline_unarchive_24
import org.signal.expressive.ui.theme.BubbleShapes
import kotlin.time.Clock
import kotlin.time.Instant

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS

private val MONTH_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

fun relativeTime(
    timestampMillis: Long,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds()
): String {
    val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
    return when {
        diff < MINUTE_MS -> "now"
        diff < HOUR_MS -> "${diff / MINUTE_MS}m"
        diff < DAY_MS -> "${diff / HOUR_MS}h"
        diff < 2 * DAY_MS -> "Yesterday"
        diff < 7 * DAY_MS -> "${diff / DAY_MS}d"
        else -> {
            val date = Instant.fromEpochMilliseconds(timestampMillis)
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
            "${MONTH_NAMES[date.month.ordinal]} ${date.day}"
        }
    }
}

fun formatClockTime(timestampMillis: Long): String {
    val dateTime = Instant.fromEpochMilliseconds(timestampMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val minute = if (dateTime.minute < 10) "0${dateTime.minute}" else dateTime.minute.toString()
    return "${dateTime.hour}:$minute"
}

fun messageStatusLabel(status: MessageStatus): String = when (status) {
    MessageStatus.Sending -> "Sending"
    MessageStatus.Sent -> "Sent"
    MessageStatus.Delivered -> "Delivered"
    MessageStatus.Read -> "Read"
}

@Composable
fun ChatListItem(
    conversation: Conversation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTogglePin: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val unread = conversation.unreadCount > 0

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (unread) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                SignalAvatar(
                    name = conversation.title,
                    colorSeed = conversation.colorSeed,
                    size = 52.dp,
                    isGroup = conversation.isGroup && !conversation.isOfficial,
                    isOfficial = conversation.isOfficial
                )
                if (conversation.isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        SignalIcon(
                            image = Res.drawable.ic_baseline_push_pin_24,
                            contentDescription = "Pinned",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = conversation.title,
                        style = if (unread) {
                            MaterialTheme.typography.titleMediumEmphasized
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (conversation.isVerified) {
                        Spacer(Modifier.width(4.dp))
                        SignalIcon(
                            image = Res.drawable.ic_baseline_shield_24,
                            contentDescription = "Verified",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (conversation.isMuted) {
                        Spacer(Modifier.width(4.dp))
                        SignalIcon(
                            image = Res.drawable.ic_outline_notifications_off_24,
                            contentDescription = "Muted",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = conversation.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(6.dp))

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = relativeTime(conversation.lastActivity),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (unread) {
                        UnreadBadge(count = conversation.unreadCount, muted = conversation.isMuted)
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(30.dp)) {
                        SignalIcon(
                            image = Res.drawable.ic_outline_more_vert_24,
                            contentDescription = "Chat options",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        ChatMenuItem(
                            icon = if (conversation.isPinned) Res.drawable.ic_outline_push_pin_24 else Res.drawable.ic_baseline_push_pin_24,
                            label = if (conversation.isPinned) "Unpin chat" else "Pin chat"
                        ) {
                            menuExpanded = false
                            onTogglePin()
                        }
                        ChatMenuItem(
                            icon = if (conversation.isMuted) Res.drawable.ic_outline_notifications_24 else Res.drawable.ic_outline_notifications_off_24,
                            label = if (conversation.isMuted) "Unmute chat" else "Mute chat"
                        ) {
                            menuExpanded = false
                            onToggleMute()
                        }
                        ChatMenuItem(
                            icon = if (conversation.isArchived) Res.drawable.ic_outline_unarchive_24 else Res.drawable.ic_outline_archive_24,
                            label = if (conversation.isArchived) "Move to inbox" else "Archive chat"
                        ) {
                            menuExpanded = false
                            onToggleArchive()
                        }
                        ChatMenuItem(icon = Res.drawable.ic_outline_delete_24, label = "Delete chat", destructive = true) {
                            menuExpanded = false
                            onDelete()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMenuItem(
    icon: DrawableResource,
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        },
        leadingIcon = {
            SignalIcon(
                image = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onClick
    )
}

@Composable
fun MessageBubble(
    message: Message,
    conversation: Conversation,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onReaction: (String) -> Unit,
    modifier: Modifier = Modifier,
    replyPreview: String? = null
) {
    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.tertiaryContainer
        message.isOutgoing -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.onTertiaryContainer
        message.isOutgoing -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val metaColor = if (message.isOutgoing && !isSelected) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start
    ) {
        if (conversation.isGroup && !message.isOutgoing) {
            Text(
                text = conversation.senderLabel(message.senderId),
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 14.dp, bottom = 2.dp)
            )
        }

        Surface(
            color = containerColor,
            contentColor = contentColor,
            shape = if (message.isOutgoing) BubbleShapes.outgoing else BubbleShapes.incoming,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(if (message.isOutgoing) BubbleShapes.outgoing else BubbleShapes.incoming)
                .clickable(onClick = onSelect)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (replyPreview != null) {
                    Surface(
                        color = LocalContentColor.current.copy(alpha = 0.12f),
                        contentColor = LocalContentColor.current,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = replyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (message.attachmentLabel != null) {
                    Text(
                        text = "\uD83D\uDCCE ${message.attachmentLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(text = message.body, style = MaterialTheme.typography.bodyLarge)
                if (message.isPinned) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        SignalIcon(
                            image = Res.drawable.ic_baseline_push_pin_24,
                            contentDescription = "Pinned message",
                            modifier = Modifier.size(13.dp),
                            tint = LocalContentColor.current
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Pinned",
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalContentColor.current
                        )
                    }
                }
            }
        }

        if (message.hasReactions) {
            Row(
                modifier = Modifier.padding(top = 4.dp, start = 6.dp, end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.reactions.forEach { (emoji, count) ->
                    Surface(
                        onClick = { onReaction(emoji) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = "$emoji $count",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = formatClockTime(message.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = metaColor
            )
            if (message.isEdited) {
                Text(
                    text = "Edited",
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    color = metaColor
                )
            }
            if (message.isOutgoing) {
                val statusIcon = when (message.status) {
                    MessageStatus.Sending -> Res.drawable.ic_outline_schedule_24
                    MessageStatus.Sent, MessageStatus.Delivered -> Res.drawable.ic_outline_check_24
                    MessageStatus.Read -> Res.drawable.ic_outline_done_all_24
                }
                SignalIcon(
                    image = statusIcon,
                    contentDescription = messageStatusLabel(message.status),
                    modifier = Modifier.size(14.dp),
                    tint = metaColor
                )
            }
        }
    }
}

/** Banner shown at the top of a conversation when it has pinned messages. */
@Composable
fun PinnedMessageBar(
    pinned: Message,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = Res.drawable.ic_baseline_push_pin_24,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pinned message",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = pinned.body,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
