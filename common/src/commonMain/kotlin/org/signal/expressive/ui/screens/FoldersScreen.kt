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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import org.signal.expressive.resources.ic_outline_create_new_folder_24
import org.signal.expressive.resources.ic_outline_delete_24
import org.signal.expressive.resources.ic_outline_edit_24
import org.signal.expressive.resources.ic_outline_folder_24
import org.signal.expressive.resources.ic_outline_keyboard_arrow_down_24
import org.signal.expressive.resources.ic_outline_keyboard_arrow_up_24
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.components.SignalPrimaryButton
import org.signal.expressive.ui.components.SignalTopBar

@Composable
fun FoldersScreen(
    folders: List<ChatFolder>,
    conversations: List<Conversation>,
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var deleteTarget by remember { mutableStateOf<ChatFolder?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        SignalTopBar(
            title = "Chat folders",
            subtitle = "Organize your chats into folders",
            actions = {
                IconButton(onClick = onCreate) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_add_24,
                        contentDescription = "New folder",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        if (folders.isEmpty()) {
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
                        .clip(MaterialShapes.Cookie12Sided.toShape())
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    SignalIcon(
                        image = Res.drawable.ic_outline_create_new_folder_24,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text("No folders yet", style = MaterialTheme.typography.titleLargeEmphasized)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Create a folder to group unread chats, groups, or a hand-picked set of conversations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                SignalPrimaryButton(
                    text = "Create folder",
                    onClick = onCreate,
                    icon = Res.drawable.ic_outline_add_24
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(folders, key = { _, folder -> folder.id }) { index, folder ->
                    val matching = conversations.filter { !it.isArchived && ChatFolderRules.matches(folder, it) }
                    val unread = matching.count { it.unreadCount > 0 }
                    FolderCard(
                        folder = folder,
                        chatCount = matching.size,
                        unreadCount = unread,
                        canMoveUp = index > 0,
                        canMoveDown = index < folders.lastIndex,
                        onEdit = { onEdit(folder.id) },
                        onDelete = { deleteTarget = folder },
                        onMoveUp = { onMoveUp(folder.id) },
                        onMoveDown = { onMoveDown(folder.id) }
                    )
                }
            }
        }
    }

    deleteTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = {
                SignalIcon(
                    image = Res.drawable.ic_outline_delete_24,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete \"${folder.name}\"?") },
            text = { Text("Chats in this folder won't be deleted - they stay in your inbox.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(folder.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FolderCard(
    folder: ChatFolder,
    chatCount: Int,
    unreadCount: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Surface(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                SignalIcon(
                    image = Res.drawable.ic_outline_folder_24,
                    contentDescription = null,
                    modifier = Modifier.size(23.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = folder.name, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    text = ChatFolderRules.describe(folder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$chatCount chats \u2022 $unreadCount unread",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                SignalIcon(
                    image = Res.drawable.ic_outline_keyboard_arrow_up_24,
                    contentDescription = "Move folder up",
                    tint = if (canMoveUp) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                SignalIcon(
                    image = Res.drawable.ic_outline_keyboard_arrow_down_24,
                    contentDescription = "Move folder down",
                    tint = if (canMoveDown) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant
                )
            }
            IconButton(onClick = onDelete) {
                SignalIcon(
                    image = Res.drawable.ic_outline_delete_24,
                    contentDescription = "Delete folder",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
