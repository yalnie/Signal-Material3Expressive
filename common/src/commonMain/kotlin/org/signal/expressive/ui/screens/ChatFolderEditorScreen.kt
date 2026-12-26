@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package org.signal.expressive.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.signal.expressive.data.ChatFolder
import org.signal.expressive.data.Conversation
import org.signal.expressive.feature.chatfolders.ChatFolderPresetOption
import org.signal.expressive.feature.chatfolders.ChatFolderRules
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_outline_delete_24
import org.signal.expressive.resources.ic_outline_group_24
import org.signal.expressive.resources.ic_outline_mark_chat_unread_24
import org.signal.expressive.resources.ic_outline_notifications_off_24
import org.signal.expressive.resources.ic_outline_person_24
import org.signal.expressive.ui.components.SectionHeader
import org.signal.expressive.ui.components.SignalAvatar
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalSwitchRow
import org.signal.expressive.ui.components.SignalTextField
import org.signal.expressive.ui.components.SignalTogglePill
import org.signal.expressive.ui.components.SignalTopBar

@Composable
fun ChatFolderEditorScreen(
    folderId: String?,
    existing: ChatFolder?,
    position: Int,
    conversations: List<Conversation>,
    onBack: () -> Unit,
    onSave: (ChatFolder) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember(folderId) {
        mutableStateOf(existing ?: ChatFolder(id = "", name = "", position = position))
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val valid = ChatFolderRules.validate(draft)
    val selectedPreset = ChatFolderPresetOption.entries.firstOrNull { option ->
        option.preset != null && ChatFolderRules.matchesPreset(draft, option.preset)
    } ?: ChatFolderPresetOption.Custom
    val previewCount = remember(draft, conversations) {
        conversations.count { !it.isArchived && ChatFolderRules.matches(draft, it) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = if (existing == null) "New folder" else "Edit folder",
            subtitle = "Choose which chats appear in this folder",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = { onSave(draft) },
                    enabled = valid
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                SignalTextField(
                    value = draft.name,
                    onValueChange = { value ->
                        draft = draft.copy(name = value.take(ChatFolder.NAME_MAX_LENGTH + 8))
                    },
                    placeholder = "Folder name",
                    label = "Name",
                    isError = draft.name.isNotEmpty() && !valid,
                    supportingText = if (draft.name.length > ChatFolder.NAME_MAX_LENGTH) {
                        "Folder names can be at most ${ChatFolder.NAME_MAX_LENGTH} characters"
                    } else {
                        "${draft.name.trim().length}/${ChatFolder.NAME_MAX_LENGTH}"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }

            item { SectionHeader("Quick presets") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChatFolderPresetOption.entries, key = { it.name }) { option ->
                        SignalTogglePill(
                            checked = selectedPreset == option,
                            onCheckedChange = {
                                val preset = option.preset
                                draft = if (preset != null) {
                                    ChatFolderRules.applyPreset(draft, preset)
                                } else {
                                    draft.copy(
                                        showOnlyUnread = false,
                                        showMutedChats = true,
                                        includeAllIndividualChats = false,
                                        includeAllGroupChats = false
                                    )
                                }
                            },
                            label = option.label
                        )
                    }
                }
            }

            item { SectionHeader("Filters") }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        SignalSwitchRow(
                            title = "Only unread chats",
                            subtitle = "Hide chats that have no unread messages",
                            checked = draft.showOnlyUnread,
                            onCheckedChange = { draft = draft.copy(showOnlyUnread = it) },
                            icon = Res.drawable.ic_outline_mark_chat_unread_24
                        )
                        SignalSwitchRow(
                            title = "Show muted chats",
                            subtitle = "Keep muted conversations visible in this folder",
                            checked = draft.showMutedChats,
                            onCheckedChange = { draft = draft.copy(showMutedChats = it) },
                            icon = Res.drawable.ic_outline_notifications_off_24
                        )
                    }
                }
            }

            item { SectionHeader("Include") }
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        SignalSwitchRow(
                            title = "All individual chats",
                            subtitle = "Every 1:1 conversation",
                            checked = draft.includeAllIndividualChats,
                            onCheckedChange = { draft = draft.copy(includeAllIndividualChats = it) },
                            icon = Res.drawable.ic_outline_person_24
                        )
                        SignalSwitchRow(
                            title = "All group chats",
                            subtitle = "Every group you are part of",
                            checked = draft.includeAllGroupChats,
                            onCheckedChange = { draft = draft.copy(includeAllGroupChats = it) },
                            icon = Res.drawable.ic_outline_group_24
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    Text(
                        text = "Chats in this folder",
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Text(
                        text = "$previewCount of ${conversations.count { !it.isArchived }} inbox chats match",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(conversations.filter { !it.isArchived }, key = { it.id }) { conversation ->
                val included = ChatFolderRules.isIncluded(draft, conversation)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable {
                            draft = ChatFolderRules.setIncluded(draft, conversation, !included)
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SignalAvatar(
                        name = conversation.title,
                        colorSeed = conversation.colorSeed,
                        size = 40.dp,
                        isGroup = conversation.isGroup && !conversation.isOfficial,
                        isOfficial = conversation.isOfficial
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (conversation.isGroup) "Group \u2022 ${conversation.memberCount} members" else "Individual chat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Checkbox(
                        checked = included,
                        onCheckedChange = { checked ->
                            draft = ChatFolderRules.setIncluded(draft, conversation, checked)
                        }
                    )
                }
            }

            if (existing != null) {
                item {
                    Spacer(Modifier.height(20.dp))
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SignalIcon(
                            image = Res.drawable.ic_outline_delete_24,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Delete folder", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${existing.name}\"?") },
            text = { Text("Your chats stay in the inbox. Only the folder is removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(existing.id)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
