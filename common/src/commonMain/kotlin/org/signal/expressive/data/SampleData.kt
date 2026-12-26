package org.signal.expressive.data

/**
 * Sample data for the shared Compose Multiplatform client. It mirrors the conversations shown in
 * Signal Desktop's storybook fixtures so every expressive component can be exercised without a
 * registered account. When the real Signal protocol layer is linked in, replace
 * [SignalRepository]'s initial state with data coming from the database.
 */
object SampleData {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    fun contacts(): List<Contact> = listOf(
        Contact("alice", "Alice", username = "alice.42", about = "Trail running & espresso", colorSeed = 1),
        Contact("bob", "Bob", username = "bob.builds", about = "Building things", colorSeed = 2),
        Contact("priya", "Priya", username = "priya.p", about = "Reading list: 47 books", colorSeed = 3),
        Contact("mom", "Mom", about = "Call me when you land \u2764\uFE0F", colorSeed = 4),
        Contact("taylor", "Taylor", username = "taylor.makes", about = "New here!", colorSeed = 5),
        Contact("signal", "Signal", username = "signal", isOfficial = true, isVerified = true, colorSeed = 0, about = "Official Signal announcements")
    )

    fun accountKeys(): AccountKeys = AccountKeys(
        aci = "8f3c2b7a-51d4-4f0e-9c1a-6b2d7e9f4a10",
        pni = "5a9e1c63-7b42-4d8f-a0c3-2e6f8d1b7c94",
        backupKey = "aB3dE9fG2hJ5kL8mN1pQ4rS7tU0vW3xY6zA9bC2dE5f",
        phoneNumber = "+1 555 010 1234",
        username = "you.42"
    )

    fun conversations(nowMillis: Long): List<Conversation> {
        val officialMessages = listOf(
            Message(
                id = "signal-1",
                conversationId = "signal",
                senderId = "signal",
                body = "Welcome to Signal! Your chats are end-to-end encrypted and always will be. Signal is a nonprofit - no ads, no trackers, no data to sell.",
                timestamp = nowMillis - 6 * DAY,
                isOutgoing = false
            ),
            Message(
                id = "signal-2",
                conversationId = "signal",
                senderId = "signal",
                body = "New in this release: chat folders, standalone registration and a fresh new look. Tap to learn more.",
                timestamp = nowMillis - 2 * HOUR,
                isOutgoing = false,
                isPinned = true
            )
        )

        val aliceMessages = listOf(
            Message(
                id = "alice-1",
                conversationId = "alice",
                senderId = "alice",
                body = "Morning! Are we still on for the hike on Saturday?",
                timestamp = nowMillis - 2 * DAY,
                isOutgoing = false
            ),
            Message(
                id = "alice-2",
                conversationId = "alice",
                senderId = Conversation.ME_ID,
                body = "Absolutely. I'll bring the trail mix \uD83D\uDE04",
                timestamp = nowMillis - 2 * DAY + 5 * MINUTE,
                isOutgoing = true,
                status = MessageStatus.Read,
                reactions = mapOf("\u2764\uFE0F" to 1)
            ),
            Message(
                id = "alice-3",
                conversationId = "alice",
                senderId = "alice",
                body = "Perfect. Sunset is at 5:12pm, let's start around 3?",
                timestamp = nowMillis - 25 * MINUTE,
                isOutgoing = false,
                isPinned = true
            )
        )

        val designMessages = listOf(
            Message(
                id = "design-1",
                conversationId = "design-crew",
                senderId = "priya",
                body = "Dropped the new motion specs in the folder - spring curves everywhere \u2728",
                timestamp = nowMillis - 3 * HOUR,
                isOutgoing = false
            ),
            Message(
                id = "design-2",
                conversationId = "design-crew",
                senderId = "devon",
                body = "The loading indicator morphing between polygons is so satisfying.",
                timestamp = nowMillis - 2 * HOUR - 20 * MINUTE,
                isOutgoing = false,
                reactions = mapOf("\uD83D\uDC4D" to 2, "\uD83C\uDF89" to 1)
            ),
            Message(
                id = "design-3",
                conversationId = "design-crew",
                senderId = Conversation.ME_ID,
                body = "Let's ship the folder chips and split send button this week.",
                timestamp = nowMillis - 90 * MINUTE,
                isOutgoing = true,
                status = MessageStatus.Delivered
            )
        )

        val bobMessages = listOf(
            Message(
                id = "bob-1",
                conversationId = "bob",
                senderId = "bob",
                body = "Did you see the new features in the latest Signal update?",
                timestamp = nowMillis - 1 * DAY,
                isOutgoing = false
            ),
            Message(
                id = "bob-2",
                conversationId = "bob",
                senderId = Conversation.ME_ID,
                body = "Yes! Chat folders and Sticker Tools are really handy.",
                timestamp = nowMillis - 1 * DAY + 12 * MINUTE,
                isOutgoing = true,
                status = MessageStatus.Read,
                isEdited = true
            )
        )

        val momMessages = listOf(
            Message(
                id = "mom-1",
                conversationId = "mom",
                senderId = "mom",
                body = "Don't forget to call your grandmother this weekend!",
                timestamp = nowMillis - 2 * DAY - 4 * HOUR,
                isOutgoing = false
            ),
            Message(
                id = "mom-2",
                conversationId = "mom",
                senderId = Conversation.ME_ID,
                body = "I won't! Talk to you Sunday \u2764\uFE0F",
                timestamp = nowMillis - 2 * DAY - 3 * HOUR,
                isOutgoing = true,
                status = MessageStatus.Read
            )
        )

        val hikingMessages = listOf(
            Message(
                id = "hike-1",
                conversationId = "weekend-hikers",
                senderId = "jonas",
                body = "Weather looks clear on Saturday. 8:00 at the north trailhead?",
                timestamp = nowMillis - 5 * HOUR,
                isOutgoing = false
            ),
            Message(
                id = "hike-2",
                conversationId = "weekend-hikers",
                senderId = "amara",
                body = "Count me in! I'll bring extra water.",
                timestamp = nowMillis - 4 * HOUR - 30 * MINUTE,
                isOutgoing = false
            ),
            Message(
                id = "hike-3",
                conversationId = "weekend-hikers",
                senderId = "mika",
                body = "Same here \uD83D\uDE4C",
                timestamp = nowMillis - 4 * HOUR,
                isOutgoing = false,
                reactions = mapOf("\uD83D\uDC4D" to 1)
            )
        )

        return listOf(
            Conversation(
                id = "alice",
                title = "Alice",
                colorSeed = 1,
                messages = aliceMessages,
                isPinned = true,
                isUnread = true,
                unreadCount = 1,
                lastActivity = aliceMessages.last().timestamp,
                username = "alice.42"
            ),
            Conversation(
                id = "design-crew",
                title = "Design Crew",
                isGroup = true,
                memberCount = 5,
                colorSeed = 2,
                messages = designMessages,
                isPinned = true,
                unreadCount = 2,
                isUnread = true,
                lastActivity = designMessages.last().timestamp
            ),
            Conversation(
                id = "signal",
                title = "Signal",
                colorSeed = 0,
                messages = officialMessages,
                isOfficial = true,
                isVerified = true,
                unreadCount = 1,
                isUnread = true,
                lastActivity = officialMessages.last().timestamp,
                username = "signal"
            ),
            Conversation(
                id = "weekend-hikers",
                title = "Weekend Hikers",
                isGroup = true,
                memberCount = 6,
                colorSeed = 6,
                messages = hikingMessages,
                isMuted = true,
                unreadCount = 3,
                isUnread = true,
                lastActivity = hikingMessages.last().timestamp
            ),
            Conversation(
                id = "bob",
                title = "Bob",
                colorSeed = 3,
                messages = bobMessages,
                lastActivity = bobMessages.last().timestamp,
                username = "bob.builds"
            ),
            Conversation(
                id = "mom",
                title = "Mom",
                colorSeed = 4,
                messages = momMessages,
                isArchived = true,
                lastActivity = momMessages.last().timestamp
            )
        )
    }

    fun defaultChatFolders(): List<ChatFolder> = listOf(
        ChatFolder(
            id = "folder-unread",
            name = "Unread",
            showOnlyUnread = true,
            showMutedChats = true,
            includeAllIndividualChats = true,
            includeAllGroupChats = true,
            position = 0
        ),
        ChatFolder(
            id = "folder-groups",
            name = "Groups",
            showOnlyUnread = false,
            showMutedChats = true,
            includeAllIndividualChats = false,
            includeAllGroupChats = true,
            position = 1
        ),
        ChatFolder(
            id = "folder-family",
            name = "Family",
            showOnlyUnread = false,
            showMutedChats = true,
            includedConversationIds = setOf("mom", "alice"),
            position = 2
        )
    )
}
