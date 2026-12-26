package org.signal.expressive.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * In-memory state holder for the shared client.
 *
 * It exposes conversations as a [StateFlow] so both the Compose UI and tests can observe changes.
 * The API is intentionally shaped like the operations Signal Desktop dispatches through its Redux
 * ducks (`conversations`, `chatFolders`, `composer`, ...) so it can later be backed by the real
 * Signal Android database / libsignal without touching the UI layer.
 */
class SignalRepository(
    initialConversations: List<Conversation> = SampleData.conversations(Clock.System.now().toEpochMilliseconds()),
    val contacts: List<Contact> = SampleData.contacts(),
    val accountKeys: AccountKeys = SampleData.accountKeys()
) {
    private val _conversations = MutableStateFlow(initialConversations)
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private var sequence: Int = initialConversations.size * 100

    fun conversation(id: String): Conversation? = _conversations.value.firstOrNull { it.id == id }

    fun updateConversation(id: String, transform: (Conversation) -> Conversation) {
        _conversations.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }

    fun sendMessage(
        conversationId: String,
        body: String,
        replyToId: String? = null,
        nowMillis: Long = Clock.System.now().toEpochMilliseconds()
    ): Message? {
        val text = body.trim()
        if (text.isEmpty() || conversation(conversationId) == null) return null
        sequence += 1
        val message = Message(
            id = "local-$sequence",
            conversationId = conversationId,
            senderId = Conversation.ME_ID,
            body = text,
            timestamp = nowMillis,
            isOutgoing = true,
            status = MessageStatus.Sent,
            replyToId = replyToId
        )
        updateConversation(conversationId) { conversation ->
            conversation.copy(
                messages = conversation.messages + message,
                lastActivity = nowMillis,
                draft = "",
                isUnread = false,
                unreadCount = 0
            )
        }
        return message
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        updateConversation(conversationId) { conversation ->
            val remaining = conversation.messages.filterNot { it.id == messageId }
            conversation.copy(
                messages = remaining.map { if (it.replyToId == messageId) it.copy(replyToId = null) else it },
                lastActivity = remaining.lastOrNull()?.timestamp ?: conversation.lastActivity
            )
        }
    }

    fun setPinned(conversationId: String, messageId: String, pinned: Boolean) {
        updateConversation(conversationId) { conversation ->
            conversation.copy(
                messages = conversation.messages.map {
                    if (it.id == messageId) it.copy(isPinned = pinned) else it
                }
            )
        }
    }

    fun toggleReaction(conversationId: String, messageId: String, emoji: String) {
        updateConversation(conversationId) { conversation ->
            conversation.copy(
                messages = conversation.messages.map { message ->
                    if (message.id != messageId) {
                        message
                    } else {
                        val current = message.reactions[emoji] ?: 0
                        val reactions = if (current > 0) {
                            message.reactions - emoji
                        } else {
                            message.reactions + (emoji to 1)
                        }
                        message.copy(reactions = reactions)
                    }
                }
            )
        }
    }

    fun markRead(conversationId: String) {
        updateConversation(conversationId) { it.copy(isUnread = false, unreadCount = 0) }
    }

    fun toggleChatPinned(conversationId: String) {
        updateConversation(conversationId) { it.copy(isPinned = !it.isPinned) }
    }

    fun toggleChatMuted(conversationId: String) {
        updateConversation(conversationId) { it.copy(isMuted = !it.isMuted) }
    }

    fun setArchived(conversationId: String, archived: Boolean) {
        updateConversation(conversationId) { it.copy(isArchived = archived, isUnread = false, unreadCount = 0) }
    }

    fun updateDraft(conversationId: String, draft: String) {
        updateConversation(conversationId) { it.copy(draft = draft) }
    }

    fun deleteConversation(conversationId: String) {
        _conversations.update { list -> list.filterNot { it.id == conversationId } }
    }

    /** Starts a fresh 1:1 conversation, mirroring Desktop's "New chat" action. */
    fun startNewChat(nowMillis: Long = Clock.System.now().toEpochMilliseconds()): String {
        sequence += 1
        val id = "chat-$sequence"
        val greeting = Message(
            id = "greeting-$sequence",
            conversationId = id,
            senderId = "taylor",
            body = "Hey! This is a new chat started from the shared client.",
            timestamp = nowMillis,
            isOutgoing = false
        )
        val conversation = Conversation(
            id = id,
            title = "Taylor",
            colorSeed = (sequence % 7) + 1,
            messages = listOf(greeting),
            lastActivity = nowMillis,
            isUnread = true,
            unreadCount = 1,
            username = "taylor.makes"
        )
        _conversations.update { listOf(conversation) + it }
        return id
    }

    /**
     * Inserts an incoming message, as if it arrived over the Signal service while the app was
     * running. Used by the "Simulate incoming message" action to exercise push notifications.
     */
    fun simulateIncomingMessage(
        conversationId: String,
        body: String,
        nowMillis: Long = Clock.System.now().toEpochMilliseconds()
    ): Message? {
        val conversation = conversation(conversationId) ?: return null
        val text = body.trim()
        if (text.isEmpty()) return null
        sequence += 1
        val senderId = when {
            conversation.isOfficial -> "signal"
            conversation.isGroup -> "priya"
            else -> conversation.id
        }
        val message = Message(
            id = "incoming-$sequence",
            conversationId = conversationId,
            senderId = senderId,
            body = text,
            timestamp = nowMillis,
            isOutgoing = false
        )
        updateConversation(conversationId) { current ->
            current.copy(
                messages = current.messages + message,
                lastActivity = nowMillis,
                isUnread = true,
                unreadCount = current.unreadCount + 1
            )
        }
        return message
    }

    /** Marks every conversation as read, used by the inbox overflow menu. */
    fun markAllRead() {
        _conversations.update { list -> list.map { it.copy(isUnread = false, unreadCount = 0) } }
    }
}
