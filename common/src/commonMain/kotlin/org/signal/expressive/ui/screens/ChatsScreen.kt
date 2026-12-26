@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)

package org.signal.expressive.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.signal.expressive.data.ChatFolder
import org.signal.expressive.data.Conversation
import org.signal.expressive.feature.chatfolders.ChatFolderRules
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_outline_add_24
import org.signal.expressive.resources.ic_outline_close_24
import org.signal.expressive.resources.ic_outline_create_new_folder_24
import org.signal.expressive.resources.ic_outline_folder_24
import org.signal.expressive.resources.ic_outline_forum_24
import org.signal.expressive.resources.ic_outline_notifications_24
import org.signal.expressive.resources.ic_outline_search_24
import org.signal.expressive.ui.components.ChatListItem
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalTextField
import org.signal.expressive.ui.components.SignalTogglePill
import org.signal.expressive.ui.components.SignalTopBar

@Composable
fun ChatsScreen(
    conversations: List<Conversation>,
    folders: List<ChatFolder>,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    onOpenChat: (String) -> Unit,
    onNewChat: () -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    onCreateFolder: () -> Unit,
    onSimulateIncoming: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchActive by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val visible = remember(conversations, folders, selectedFolderId, query) {
        val base = if (selectedFolderId == null) {
            conversations.filter { !it.isArchived }
        } else {
            ChatFolderRules.filter(conversations, folders, selectedFolderId)
        }
        val trimmed = query.trim()
        val searched = if (trimmed.isEmpty()) {
            base
        } else {
            base.filter { conversation ->
                conversation.title.contains(trimmed, ignoreCase = true) ||
                    conversation.messages.any { it.body.contains(trimmed, ignoreCase = true) }
            }
        }
        searched.sortedWith(
            compareByDescending<Conversation> { it.isPinned }.thenByDescending { it.lastActivity }
        )
    }

    val unreadChats = conversations.count { it.unreadCount > 0 && !it.isArchived }
    val unreadMessages = conversations.sumOf { it.unreadCount }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SignalTopBar(
                title = if (selectedFolderId == null) "Chats" else folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Chats",
                subtitle = "$unreadChats chats with $unreadMessages unread messages",
                actions = {
                    IconButton(onClick = onSimulateIncoming) {
                        SignalIcon(
                            image = Res.drawable.ic_outline_notifications_24,
                            contentDescription = "Simulate incoming message",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            searchActive = !searchActive
                            if (!searchActive) query = ""
                        }
                    ) {
                        SignalIcon(
                            image = if (searchActive) Res.drawable.ic_outline_close_24 else Res.drawable.ic_outline_search_24,
                            contentDescription = if (searchActive) "Close search" else "Search",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )

            if (searchActive) {
                SignalTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search chats and messages",
                    leadingIcon = Res.drawable.ic_outline_search_24,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(4.dp))
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all") {
                    SignalTogglePill(
                        checked = selectedFolderId == null,
                        onCheckedChange = { onSelectFolder(null) },
                        label = "All",
                        icon = Res.drawable.ic_outline_forum_24
                    )
                }
                items(folders, key = { it.id }) { folder ->
                    SignalTogglePill(
                        checked = selectedFolderId == folder.id,
                        onCheckedChange = {
                            onSelectFolder(if (selectedFolderId == folder.id) null else folder.id)
                        },
                        label = folder.name,
                        icon = Res.drawable.ic_outline_folder_24
                    )
                }
                item(key = "new-folder") {
                    SignalTogglePill(
                        checked = false,
                        onCheckedChange = { onCreateFolder() },
                        label = "New folder",
                        icon = Res.drawable.ic_outline_create_new_folder_24
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            if (visible.isEmpty()) {
                EmptyInbox(
                    title = if (query.isNotBlank()) "No matches" else "No chats here yet",
                    subtitle = if (query.isNotBlank()) {
                        "Try a different name or a word from a message."
                    } else {
                        "Start a new conversation or add chats to this folder in the folder editor."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(visible, key = { it.id }) { conversation ->
                        ChatListItem(
                            conversation = conversation,
                            onClick = { onOpenChat(conversation.id) },
                            onTogglePin = { onTogglePin(conversation.id) },
                            onToggleMute = { onToggleMute(conversation.id) },
                            onToggleArchive = { onToggleArchive(conversation.id) },
                            onDelete = { onDelete(conversation.id) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onNewChat,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            shape = MaterialTheme.shapes.largeIncreased,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            SignalIcon(
                image = Res.drawable.ic_outline_add_24,
                contentDescription = "New chat",
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun EmptyInbox(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            SignalIcon(
                image = Res.drawable.ic_outline_forum_24,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(text = title, style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
