package org.signal.expressive.data

import kotlinx.serialization.Serializable

/** A person or bot a conversation can be addressed to. */
@Serializable
data class Contact(
    val id: String,
    val name: String,
    val username: String? = null,
    val about: String? = null,
    val colorSeed: Int = 0,
    val isOfficial: Boolean = false,
    val isVerified: Boolean = false
)

@Serializable
enum class MessageStatus { Sending, Sent, Delivered, Read }

@Serializable
data class Message(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val body: String,
    val timestamp: Long,
    val isOutgoing: Boolean,
    val status: MessageStatus = MessageStatus.Read,
    val reactions: Map<String, Int> = emptyMap(),
    val isPinned: Boolean = false,
    val isEdited: Boolean = false,
    val replyToId: String? = null,
    val attachmentLabel: String? = null
) {
    val hasReactions: Boolean get() = reactions.isNotEmpty()
}

@Serializable
data class Conversation(
    val id: String,
    val title: String,
    val isGroup: Boolean = false,
    val memberCount: Int = 2,
    val colorSeed: Int = 0,
    val messages: List<Message> = emptyList(),
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    val isUnread: Boolean = false,
    val unreadCount: Int = 0,
    val lastActivity: Long = 0L,
    val isOfficial: Boolean = false,
    val isVerified: Boolean = false,
    val username: String? = null,
    val draft: String = ""
) {
    val lastMessage: Message? get() = messages.lastOrNull()
    val pinnedMessages: List<Message> get() = messages.filter { it.isPinned }

    val subtitle: String
        get() {
            val last = lastMessage ?: return if (isGroup) "$memberCount members" else "No messages yet"
            val prefix = when {
                last.isOutgoing -> "You: "
                isGroup -> senderLabel(last.senderId) + ": "
                else -> ""
            }
            return prefix + (last.body.ifBlank { last.attachmentLabel ?: "Attachment" })
        }

    fun senderLabel(senderId: String): String = when (senderId) {
        ME_ID -> "You"
        else -> SAMPLE_CONTACT_NAMES[senderId] ?: senderId.substringBefore('-').replaceFirstChar { it.uppercase() }
    }

    companion object {
        const val ME_ID: String = "me"
    }
}

/** Contact names used to resolve sender labels inside sample group conversations. */
val SAMPLE_CONTACT_NAMES: Map<String, String> = mapOf(
    "alice" to "Alice",
    "bob" to "Bob",
    "priya" to "Priya",
    "mom" to "Mom",
    "taylor" to "Taylor",
    "signal" to "Signal",
    "devon" to "Devon",
    "mika" to "Mika",
    "jonas" to "Jonas",
    "amara" to "Amara"
)

@Serializable
enum class ChatFolderType { All, Custom }

/**
 * Port of Signal Desktop's `ChatFolder` (`ts/types/ChatFolder.std.ts`).
 *
 * A folder matches chats when they are included (either via the "all individual chats" /
 * "all group chats" switches, or explicitly in [includedConversationIds]), not excluded,
 * and satisfy the unread / muted filters.
 */
@Serializable
data class ChatFolder(
    val id: String,
    val name: String,
    val type: ChatFolderType = ChatFolderType.Custom,
    val showOnlyUnread: Boolean = false,
    val showMutedChats: Boolean = true,
    val includeAllIndividualChats: Boolean = false,
    val includeAllGroupChats: Boolean = false,
    val includedConversationIds: Set<String> = emptySet(),
    val excludedConversationIds: Set<String> = emptySet(),
    val position: Int = 0
) {
    val isAllChats: Boolean
        get() = type == ChatFolderType.All ||
            (!showOnlyUnread && includeAllIndividualChats && includeAllGroupChats &&
                includedConversationIds.isEmpty() && excludedConversationIds.isEmpty())

    companion object {
        const val NAME_MAX_LENGTH: Int = 32
    }
}

/** Signal account keys shown in the "Account keys" screen, ported from Signal Desktop. */
data class AccountKeys(
    val aci: String,
    val pni: String,
    val backupKey: String,
    val phoneNumber: String,
    val username: String
)

/** A single reaction option in the picker. */
val REACTION_EMOJIS: List<String> = listOf("\uD83D\uDC4D", "\u2764\uFE0F", "\uD83D\uDE02", "\uD83D\uDE2E", "\uD83D\uDE22", "\uD83C\uDF89")
