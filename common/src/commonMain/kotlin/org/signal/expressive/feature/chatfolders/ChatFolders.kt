package org.signal.expressive.feature.chatfolders

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.signal.expressive.data.ChatFolder
import org.signal.expressive.data.ChatFolderType
import org.signal.expressive.data.Conversation

/**
 * Folder matching rules ported from Signal Desktop
 * (`ts/types/ChatFolder.std.ts`, `isConversationInChatFolder`).
 */
object ChatFolderRules {
    const val NAME_MAX_LENGTH: Int = ChatFolder.NAME_MAX_LENGTH

    val UNREAD_CHATS_PRESET = ChatFolder(
        id = "",
        name = "",
        showOnlyUnread = true,
        showMutedChats = true,
        includeAllIndividualChats = true,
        includeAllGroupChats = true
    )

    val INDIVIDUAL_CHATS_PRESET = ChatFolder(
        id = "",
        name = "",
        includeAllIndividualChats = true
    )

    val GROUP_CHATS_PRESET = ChatFolder(
        id = "",
        name = "",
        includeAllGroupChats = true
    )

    /** Mirrors Desktop's `validateChatFolderParams`: non-empty name of at most 32 characters. */
    fun validate(folder: ChatFolder): Boolean {
        val trimmed = folder.name.trim()
        return trimmed.isNotEmpty() && trimmed.length <= NAME_MAX_LENGTH
    }

    fun matchesPreset(folder: ChatFolder, preset: ChatFolder): Boolean =
        folder.showOnlyUnread == preset.showOnlyUnread &&
            folder.showMutedChats == preset.showMutedChats &&
            folder.includeAllIndividualChats == preset.includeAllIndividualChats &&
            folder.includeAllGroupChats == preset.includeAllGroupChats

    /** True when [conversation] should be listed inside [folder]. */
    fun matches(folder: ChatFolder, conversation: Conversation): Boolean {
        if (folder.type == ChatFolderType.All) {
            return folder.showMutedChats || !conversation.isMuted
        }
        if (!folder.showMutedChats && conversation.isMuted) {
            return false
        }
        if (conversation.id in folder.excludedConversationIds) {
            return false
        }
        val includedByType =
            (folder.includeAllIndividualChats && !conversation.isGroup) ||
                (folder.includeAllGroupChats && conversation.isGroup)
        val included = includedByType || conversation.id in folder.includedConversationIds
        if (!included) {
            return false
        }
        if (folder.showOnlyUnread && conversation.unreadCount == 0) {
            return false
        }
        return true
    }

    fun filter(
        conversations: List<Conversation>,
        folders: List<ChatFolder>,
        selectedFolderId: String?
    ): List<Conversation> {
        val folder = folders.firstOrNull { it.id == selectedFolderId }
            ?: return conversations.filter { !it.isArchived }
        return conversations.filter { !it.isArchived && matches(folder, it) }
    }

    /** True when [conversation] is currently included in [folder], used to back checkboxes. */
    fun isIncluded(folder: ChatFolder, conversation: Conversation): Boolean = when {
        conversation.id in folder.excludedConversationIds -> false
        folder.includeAllIndividualChats && !conversation.isGroup -> true
        folder.includeAllGroupChats && conversation.isGroup -> true
        else -> conversation.id in folder.includedConversationIds
    }

    /**
     * Toggles [conversation] in [folder] the same way the Desktop edit page does: if a catch-all
     * switch already includes the chat we add it to the exclusion list, otherwise we add or
     * remove it from the explicit include list.
     */
    fun setIncluded(folder: ChatFolder, conversation: Conversation, included: Boolean): ChatFolder {
        val coveredByCatchAll =
            (folder.includeAllIndividualChats && !conversation.isGroup) ||
                (folder.includeAllGroupChats && conversation.isGroup)

        return if (coveredByCatchAll) {
            folder.copy(
                excludedConversationIds = if (included) {
                    folder.excludedConversationIds - conversation.id
                } else {
                    folder.excludedConversationIds + conversation.id
                }
            )
        } else {
            folder.copy(
                includedConversationIds = if (included) {
                    folder.includedConversationIds + conversation.id
                } else {
                    folder.includedConversationIds - conversation.id
                }
            )
        }
    }

    fun applyPreset(folder: ChatFolder, preset: ChatFolder): ChatFolder = folder.copy(
        showOnlyUnread = preset.showOnlyUnread,
        showMutedChats = preset.showMutedChats,
        includeAllIndividualChats = preset.includeAllIndividualChats,
        includeAllGroupChats = preset.includeAllGroupChats,
        includedConversationIds = if (preset.includeAllIndividualChats || preset.includeAllGroupChats) {
            emptySet()
        } else {
            folder.includedConversationIds
        },
        excludedConversationIds = emptySet()
    )

    fun describe(folder: ChatFolder): String = when {
        folder.type == ChatFolderType.All -> "Every chat in your inbox"
        matchesPreset(folder, UNREAD_CHATS_PRESET) -> "Unread chats only"
        matchesPreset(folder, INDIVIDUAL_CHATS_PRESET) && !folder.showOnlyUnread -> "All individual chats"
        matchesPreset(folder, GROUP_CHATS_PRESET) && !folder.showOnlyUnread -> "All group chats"
        folder.includeAllIndividualChats && folder.includeAllGroupChats && !folder.showOnlyUnread && folder.showMutedChats -> "All chats"
        else -> buildList {
            if (folder.showOnlyUnread) add("Unread only")
            if (!folder.showMutedChats) add("No muted chats")
            if (folder.includedConversationIds.isNotEmpty()) add("${folder.includedConversationIds.size} selected")
            if (folder.excludedConversationIds.isNotEmpty()) add("${folder.excludedConversationIds.size} excluded")
        }.joinToString(" \u2022 ").ifEmpty { "Custom folder" }
    }
}

/** Ordering presets used by the folder editor, inspired by Signal Desktop's folder presets. */
enum class ChatFolderPresetOption(val label: String, val preset: ChatFolder?) {
    AllChats(
        "All chats",
        ChatFolder(
            id = "",
            name = "",
            showOnlyUnread = false,
            showMutedChats = true,
            includeAllIndividualChats = true,
            includeAllGroupChats = true
        )
    ),
    Unread("Unread", ChatFolderRules.UNREAD_CHATS_PRESET),
    Individual("Individual", ChatFolderRules.INDIVIDUAL_CHATS_PRESET),
    Groups("Groups", ChatFolderRules.GROUP_CHATS_PRESET),
    Custom("Custom", null)
}

/** Observable store backing the chat folder screens and the inbox filter strip. */
class ChatFoldersStore(initial: List<ChatFolder> = emptyList()) {
    private var idSequence: Int = initial.size
    private val _folders = MutableStateFlow(initial.sortedBy { it.position }.mapIndexed { index, f -> f.copy(position = index) })
    val folders: StateFlow<List<ChatFolder>> = _folders.asStateFlow()

    private fun newId(): String {
        idSequence += 1
        return "folder-$idSequence"
    }

    /** Creates a folder. Returns `null` when the name is invalid. */
    fun create(draft: ChatFolder): ChatFolder? {
        if (!ChatFolderRules.validate(draft)) return null
        val created = draft.copy(
            id = draft.id.ifBlank { newId() },
            name = draft.name.trim(),
            position = _folders.value.size
        )
        _folders.update { it + created }
        return created
    }

    /** Creates or updates [folder] depending on whether it already exists. */
    fun save(folder: ChatFolder): ChatFolder? {
        val existing = _folders.value.firstOrNull { it.id == folder.id }
        return if (existing == null) create(folder) else update(folder)
    }

    fun update(folder: ChatFolder): ChatFolder? {
        if (!ChatFolderRules.validate(folder)) return null
        val cleaned = folder.copy(name = folder.name.trim())
        var changed = false
        _folders.update { list ->
            val mapped = list.map {
                if (it.id == cleaned.id) {
                    changed = true
                    cleaned.copy(position = it.position)
                } else {
                    it
                }
            }
            if (changed) mapped else list
        }
        return cleaned.takeIf { changed }
    }

    fun delete(id: String) {
        _folders.update { list ->
            list.filterNot { it.id == id }.mapIndexed { index, folder -> folder.copy(position = index) }
        }
    }

    fun move(id: String, offset: Int) {
        _folders.update { list ->
            val index = list.indexOfFirst { it.id == id }
            val target = index + offset
            if (index == -1 || target !in list.indices) {
                list
            } else {
                val mutable = list.toMutableList()
                val item = mutable.removeAt(index)
                mutable.add(target, item)
                mutable.mapIndexed { i, folder -> folder.copy(position = i) }
            }
        }
    }

    /** Built-in "All chats" folder used when [selectedFolderId] is `null`. */
    fun allChatsFolder(): ChatFolder = ChatFolder(
        id = ALL_CHATS_ID,
        name = "All",
        type = ChatFolderType.All,
        position = -1
    )

    companion object {
        const val ALL_CHATS_ID: String = "all"
    }
}
