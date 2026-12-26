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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.signal.expressive.data.Conversation
import org.signal.expressive.data.REACTION_EMOJIS
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_push_pin_24
import org.signal.expressive.resources.ic_baseline_shield_24
import org.signal.expressive.resources.ic_baseline_videocam_24
import org.signal.expressive.resources.ic_outline_arrow_back_24
import org.signal.expressive.resources.ic_outline_attach_file_24
import org.signal.expressive.resources.ic_outline_call_24
import org.signal.expressive.resources.ic_outline_close_24
import org.signal.expressive.resources.ic_outline_delete_24
import org.signal.expressive.resources.ic_outline_mic_24
import org.signal.expressive.resources.ic_outline_mood_24
import org.signal.expressive.resources.ic_outline_push_pin_24
import org.signal.expressive.resources.ic_outline_reply_24
import org.signal.expressive.ui.components.MessageBubble
import org.signal.expressive.ui.components.PinnedMessageBar
import org.signal.expressive.ui.components.SignalAvatar
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalSendSplitButton

@Composable
fun ChatScreen(
    conversation: Conversation,
    onBack: () -> Unit,
    onSend: (String, String?) -> Unit,
    onDraftChange: (String) -> Unit,
    onToggleReaction: (String, String) -> Unit,
    onSetPinned: (String, Boolean) -> Unit,
    onDeleteMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var selectedMessageId by remember(conversation.id) { mutableStateOf<String?>(null) }
    var replyToId by remember(conversation.id) { mutableStateOf<String?>(null) }
    var draft by remember(conversation.id) { mutableStateOf(conversation.draft) }

    LaunchedEffect(conversation.id, conversation.messages.size) {
        if (conversation.messages.isNotEmpty()) {
            listState.animateScrollToItem(conversation.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Conversation header with avatar, verified badge and quick call actions.
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_arrow_back_24,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                SignalAvatar(
                    name = conversation.title,
                    colorSeed = conversation.colorSeed,
                    size = 40.dp,
                    isGroup = conversation.isGroup && !conversation.isOfficial,
                    isOfficial = conversation.isOfficial
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = conversation.title,
                            style = MaterialTheme.typography.titleMediumEmphasized,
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
                    }
                    Text(
                        text = when {
                            conversation.isOfficial -> "Official account"
                            conversation.isGroup -> "${conversation.memberCount} members"
                            conversation.username != null -> "@${conversation.username}"
                            else -> "End-to-end encrypted"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {}) {
                    SignalIcon(
                        image = Res.drawable.ic_baseline_videocam_24,
                        contentDescription = "Video call",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {}) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_call_24,
                        contentDescription = "Call",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        val pinned = conversation.pinnedMessages.lastOrNull()
        if (pinned != null) {
            PinnedMessageBar(
                pinned = pinned,
                onClick = {
                    val index = conversation.messages.indexOfFirst { it.id == pinned.id }
                    if (index >= 0) {
                        scope.launch { listState.animateScrollToItem(index) }
                        selectedMessageId = pinned.id
                    }
                }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(conversation.messages, key = { it.id }) { message ->
                val replyTarget = message.replyToId?.let { id -> conversation.messages.firstOrNull { it.id == id } }
                MessageBubble(
                    message = message,
                    conversation = conversation,
                    isSelected = selectedMessageId == message.id,
                    onSelect = {
                        selectedMessageId = if (selectedMessageId == message.id) null else message.id
                    },
                    onReaction = { emoji -> onToggleReaction(message.id, emoji) },
                    replyPreview = replyTarget?.let { "${conversation.senderLabel(it.senderId)}: ${it.body}" }
                )
            }
        }

        // Expressive floating toolbar for the selected message.
        val selected = conversation.messages.firstOrNull { it.id == selectedMessageId }
        if (selected != null) {
            HorizontalFloatingToolbar(
                expanded = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                content = {
                    REACTION_EMOJIS.take(4).forEach { emoji ->
                        IconButton(onClick = { onToggleReaction(selected.id, emoji) }) {
                            Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    IconButton(
                        onClick = {
                            onSetPinned(selected.id, !selected.isPinned)
                            selectedMessageId = null
                        }
                    ) {
                        SignalIcon(
                            image = if (selected.isPinned) Res.drawable.ic_baseline_push_pin_24 else Res.drawable.ic_outline_push_pin_24,
                            contentDescription = if (selected.isPinned) "Unpin message" else "Pin message",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            replyToId = selected.id
                            selectedMessageId = null
                        }
                    ) {
                        SignalIcon(
                            image = Res.drawable.ic_outline_reply_24,
                            contentDescription = "Reply",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            if (replyToId == selected.id) replyToId = null
                            onDeleteMessage(selected.id)
                            selectedMessageId = null
                        }
                    ) {
                        SignalIcon(
                            image = Res.drawable.ic_outline_delete_24,
                            contentDescription = "Delete message",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
        }

        // Composer with reply preview, expressive text field and split send button.
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                val replyTarget = replyToId?.let { id -> conversation.messages.firstOrNull { it.id == id } }
                if (replyTarget != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Replying to ${conversation.senderLabel(replyTarget.senderId)}",
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = replyTarget.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyToId = null }) {
                            SignalIcon(
                                image = Res.drawable.ic_outline_close_24,
                                contentDescription = "Cancel reply",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = {}) {
                        SignalIcon(
                            image = Res.drawable.ic_outline_attach_file_24,
                            contentDescription = "Attach file",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            onDraftChange(it)
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "Message ${conversation.title}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        shape = MaterialTheme.shapes.extraLarge,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        trailingIcon = {
                            IconButton(onClick = {}) {
                                SignalIcon(
                                    image = Res.drawable.ic_outline_mood_24,
                                    contentDescription = "Emoji",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    if (draft.isBlank()) {
                        FilledIconButton(
                            onClick = {},
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            SignalIcon(
                                image = Res.drawable.ic_outline_mic_24,
                                contentDescription = "Record voice message",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        SignalSendSplitButton(
                            onSend = {
                                onSend(draft, replyToId)
                                draft = ""
                                replyToId = null
                                selectedMessageId = null
                            },
                            onSchedule = {
                                onSend(draft, replyToId)
                                draft = ""
                                replyToId = null
                                selectedMessageId = null
                            },
                            enabled = draft.isNotBlank()
                        )
                    }
                }
            }
        }
    }
}
