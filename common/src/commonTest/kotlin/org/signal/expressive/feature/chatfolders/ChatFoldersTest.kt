package org.signal.expressive.feature.chatfolders

import org.signal.expressive.data.ChatFolder
import org.signal.expressive.data.ChatFolderType
import org.signal.expressive.data.Conversation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatFoldersTest {
    private fun conversation(
        id: String,
        isGroup: Boolean = false,
        isMuted: Boolean = false,
        isArchived: Boolean = false,
        unreadCount: Int = 0
    ) = Conversation(
        id = id,
        title = id,
        isGroup = isGroup,
        isMuted = isMuted,
        isArchived = isArchived,
        unreadCount = unreadCount
    )

    private val conversations = listOf(
        conversation("alice", unreadCount = 2),
        conversation("bob"),
        conversation("muted-group", isGroup = true, isMuted = true, unreadCount = 1),
        conversation("hikers", isGroup = true, unreadCount = 3),
        conversation("archived", isArchived = true, unreadCount = 5)
    )

    @Test
    fun unreadPresetOnlyMatchesUnreadInboxChats() {
        val folder = ChatFolder(id = "unread", name = "Unread").let {
            ChatFolderRules.applyPreset(it, ChatFolderRules.UNREAD_CHATS_PRESET)
        }
        val matched = conversations.filter { !it.isArchived && ChatFolderRules.matches(folder, it) }.map { it.id }
        assertEquals(listOf("alice", "muted-group", "hikers"), matched)
    }

    @Test
    fun mutedChatsCanBeHidden() {
        val folder = ChatFolder(
            id = "groups",
            name = "Groups",
            includeAllGroupChats = true,
            showMutedChats = false
        )
        val matched = conversations.filter { ChatFolderRules.matches(folder, it) }.map { it.id }
        assertEquals(listOf("hikers"), matched)
    }

    @Test
    fun excludeListOverridesCatchAllSwitches() {
        val folder = ChatFolder(
            id = "all-but-bob",
            name = "No Bob",
            includeAllIndividualChats = true,
            includeAllGroupChats = true,
            excludedConversationIds = setOf("bob")
        )
        assertFalse(ChatFolderRules.matches(folder, conversations[1]))
        assertTrue(ChatFolderRules.matches(folder, conversations[0]))

        val afterReinclude = ChatFolderRules.setIncluded(folder, conversations[1], true)
        assertTrue(ChatFolderRules.matches(afterReinclude, conversations[1]))
        assertTrue(afterReinclude.excludedConversationIds.isEmpty())

        val afterExclude = ChatFolderRules.setIncluded(afterReinclude, conversations[1], false)
        assertEquals(setOf("bob"), afterExclude.excludedConversationIds)
    }

    @Test
    fun explicitIncludeListWorksWithoutCatchAllSwitches() {
        var folder = ChatFolder(id = "family", name = "Family")
        folder = ChatFolderRules.setIncluded(folder, conversations[0], true)
        folder = ChatFolderRules.setIncluded(folder, conversations[3], true)
        assertEquals(setOf("alice", "hikers"), folder.includedConversationIds)

        val matched = conversations.filter { !it.isArchived && ChatFolderRules.matches(folder, it) }.map { it.id }
        assertEquals(listOf("alice", "hikers"), matched)

        folder = ChatFolderRules.setIncluded(folder, conversations[0], false)
        assertEquals(setOf("hikers"), folder.includedConversationIds)
    }

    @Test
    fun allChatsFolderMatchesEveryInboxConversation() {
        val all = ChatFolder(id = "all", name = "All", type = ChatFolderType.All)
        val matched = ChatFolderRules.filter(conversations, listOf(all), "all").map { it.id }
        assertEquals(listOf("alice", "bob", "muted-group", "hikers"), matched)
    }

    @Test
    fun validationMirrorsDesktopLimits() {
        assertTrue(ChatFolderRules.validate(ChatFolder(id = "", name = "  Friends ")))
        assertFalse(ChatFolderRules.validate(ChatFolder(id = "", name = "   ")))
        assertFalse(ChatFolderRules.validate(ChatFolder(id = "", name = "x".repeat(33))))
        assertTrue(ChatFolderRules.validate(ChatFolder(id = "", name = "x".repeat(32))))
    }

    @Test
    fun presetsAreDetected() {
        val unread = ChatFolderRules.applyPreset(ChatFolder(id = "u", name = "Unread"), ChatFolderRules.UNREAD_CHATS_PRESET)
        assertTrue(ChatFolderRules.matchesPreset(unread, ChatFolderRules.UNREAD_CHATS_PRESET))
        assertFalse(ChatFolderRules.matchesPreset(unread, ChatFolderRules.GROUP_CHATS_PRESET))
    }

    @Test
    fun storeCrudAndOrdering() {
        val store = ChatFoldersStore()
        val first = store.create(ChatFolder(id = "", name = "  First  "))
        val second = store.create(ChatFolder(id = "", name = "Second", showOnlyUnread = true))
        assertNotNull(first)
        assertNotNull(second)
        assertEquals("First", first.name)
        assertEquals(0, first.position)
        assertEquals(1, second.position)
        assertNull(store.create(ChatFolder(id = "", name = "")))

        store.move(second.id, -1)
        assertEquals(listOf("Second", "First"), store.folders.value.map { it.name })
        assertEquals(listOf(0, 1), store.folders.value.map { it.position })

        val updated = store.update(first.copy(name = "Renamed"))
        assertEquals("Renamed", updated?.name)
        assertEquals("Renamed", store.folders.value.first { it.id == first.id }.name)

        store.delete(first.id)
        assertEquals(listOf("Second"), store.folders.value.map { it.name })
        assertEquals(0, store.folders.value.single().position)
    }

    @Test
    fun describeSummarizesFolderRules() {
        assertEquals("Every chat in your inbox", ChatFolderRules.describe(ChatFolder(id = "a", name = "All", type = ChatFolderType.All)))
        assertEquals(
            "Unread chats only",
            ChatFolderRules.describe(ChatFolderRules.applyPreset(ChatFolder(id = "u", name = "Unread"), ChatFolderRules.UNREAD_CHATS_PRESET))
        )
    }
}
