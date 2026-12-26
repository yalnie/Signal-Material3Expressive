@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, kotlin.time.ExperimentalTime::class)

package org.signal.expressive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.signal.expressive.data.SampleData
import org.signal.expressive.data.SignalRepository
import org.signal.expressive.feature.chatfolders.ChatFoldersStore
import org.signal.expressive.feature.stickertools.StickerStore
import org.signal.expressive.notifications.DesktopNotification
import org.signal.expressive.notifications.NotificationPermission
import org.signal.expressive.notifications.PlatformNotifications
import org.signal.expressive.feature.stickertools.sampleStickerPacks
import org.signal.expressive.resources.Res
import org.signal.expressive.resources.ic_baseline_auto_awesome_24
import org.signal.expressive.resources.ic_baseline_chat_24
import org.signal.expressive.resources.ic_baseline_folder_24
import org.signal.expressive.resources.ic_baseline_settings_24
import org.signal.expressive.resources.ic_outline_auto_awesome_24
import org.signal.expressive.resources.ic_outline_chat_24
import org.signal.expressive.resources.ic_outline_folder_24
import org.signal.expressive.resources.ic_outline_settings_24
import org.signal.expressive.ui.components.SignalIcon
import org.signal.expressive.ui.screens.AccountKeysScreen
import org.signal.expressive.ui.screens.AppearanceScreen
import org.signal.expressive.ui.screens.ChatFolderEditorScreen
import org.signal.expressive.ui.screens.ChatScreen
import org.signal.expressive.ui.screens.ChatsScreen
import org.signal.expressive.ui.screens.ExpressiveShowcaseScreen
import org.signal.expressive.ui.screens.FoldersScreen
import org.signal.expressive.ui.screens.SettingsScreen
import org.signal.expressive.ui.screens.StandaloneRegistrationScreen
import org.signal.expressive.ui.screens.StickerToolsScreen
import org.signal.expressive.ui.theme.AccentColor
import org.signal.expressive.ui.theme.SignalExpressiveTheme
import org.signal.expressive.ui.theme.ThemeMode
import org.signal.expressive.ui.theme.isDark
import kotlin.time.Clock

/** Navigation destinations of the shared Compose Multiplatform client. */
sealed interface AppScreen {
    data object Chats : AppScreen
    data class Chat(val conversationId: String) : AppScreen
    data object Folders : AppScreen
    data class ChatFolderEditor(val folderId: String?) : AppScreen
    data object Showcase : AppScreen
    data object Settings : AppScreen
    data object Appearance : AppScreen
    data object AccountKeys : AppScreen
    data object StandaloneRegistration : AppScreen
    data object StickerTools : AppScreen
}

private val AppScreen.isTopLevel: Boolean
    get() = this == AppScreen.Chats || this == AppScreen.Folders ||
        this == AppScreen.Showcase || this == AppScreen.Settings

private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_ACCENT = "accent_color"

/**
 * Root composable shared by the Android, Desktop (JVM) and iOS targets.
 *
 * The layout follows Signal Desktop's information architecture (chats, folders, settings) and is
 * themed with Material 3 Expressive. State is kept in [SignalRepository] and [ChatFoldersStore]
 * so it can be swapped for the real Signal backend without changing the screens.
 */
@Composable
fun SignalExpressiveApp(
    modifier: Modifier = Modifier,
    repository: SignalRepository = remember { SignalRepository() },
    chatFoldersStore: ChatFoldersStore = remember { ChatFoldersStore(SampleData.defaultChatFolders()) },
    stickerStore: StickerStore = remember { StickerStore(sampleStickerPacks()) },
    initialScreen: AppScreen = AppScreen.Chats
) {
    var themeMode by remember {
        mutableStateOf(ThemeMode.fromKey(PlatformSettings.getString(KEY_THEME_MODE)))
    }
    var accent by remember {
        mutableStateOf(AccentColor.fromKey(PlatformSettings.getString(KEY_ACCENT)))
    }
    val conversations by repository.conversations.collectAsState()
    val folders by chatFoldersStore.folders.collectAsState()
    val backStack = remember { mutableStateListOf<AppScreen>(initialScreen) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }

    val current = backStack.last()
    val openConversationId = (current as? AppScreen.Chat)?.conversationId
    val seenMessageIds = remember {
        repository.conversations.value.flatMap { conversation -> conversation.messages.map { it.id } }.toMutableSet()
    }

    // Push notifications: new incoming messages raise a desktop/Windows toast (like Signal
    // Desktop's WindowsNotifications service) unless the chat is open, muted or notifications are off.
    LaunchedEffect(conversations, openConversationId) {
        val notificationsEnabled = PlatformSettings.getBoolean("notifications", true)
        for (conversation in conversations) {
            for (message in conversation.messages) {
                if (!seenMessageIds.add(message.id)) continue
                if (message.isOutgoing) continue
                if (!notificationsEnabled) continue
                if (conversation.id == openConversationId) continue
                if (conversation.isMuted) continue

                if (PlatformNotifications.permission() == NotificationPermission.NotDetermined) {
                    PlatformNotifications.requestPermission()
                }
                val body = if (conversation.isGroup) {
                    "${conversation.senderLabel(message.senderId)}: ${message.body}"
                } else {
                    message.body
                }
                PlatformNotifications.notify(
                    DesktopNotification(
                        id = message.id,
                        conversationId = conversation.id,
                        heading = conversation.title,
                        body = body,
                        sentAtMillis = message.timestamp
                    )
                )
            }
        }
    }

    fun navigate(screen: AppScreen) {
        if (backStack.last() != screen) backStack.add(screen)
    }

    fun navigateTopLevel(screen: AppScreen) {
        backStack.clear()
        backStack.add(screen)
    }

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    SignalExpressiveTheme(darkTheme = themeMode.isDark(), accent = accent) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (val screen = current) {
                        AppScreen.Chats -> ChatsScreen(
                            conversations = conversations,
                            folders = folders,
                            selectedFolderId = selectedFolderId,
                            onSelectFolder = { selectedFolderId = it },
                            onOpenChat = { id ->
                                repository.markRead(id)
                                navigate(AppScreen.Chat(id))
                            },
                            onNewChat = {
                                val id = repository.startNewChat()
                                navigate(AppScreen.Chat(id))
                            },
                            onTogglePin = { id -> repository.toggleChatPinned(id) },
                            onToggleMute = { id -> repository.toggleChatMuted(id) },
                            onToggleArchive = { id ->
                                val archived = conversations.firstOrNull { it.id == id }?.isArchived == true
                                repository.setArchived(id, !archived)
                            },
                            onDelete = { id -> repository.deleteConversation(id) },
                            onCreateFolder = { navigate(AppScreen.ChatFolderEditor(null)) },
                            onSimulateIncoming = {
                                val target = conversations.firstOrNull { !it.isArchived && !it.isMuted }
                                    ?: conversations.firstOrNull()
                                if (target != null) {
                                    repository.simulateIncomingMessage(
                                        conversationId = target.id,
                                        body = "Hey! This is a simulated incoming message \uD83D\uDD14"
                                    )
                                }
                            }
                        )

                        is AppScreen.Chat -> {
                            val conversation = conversations.firstOrNull { it.id == screen.conversationId }
                            if (conversation == null) {
                                LaunchedEffect(screen.conversationId) { goBack() }
                            } else {
                                ChatScreen(
                                    conversation = conversation,
                                    onBack = { goBack() },
                                    onSend = { body, replyToId ->
                                        repository.sendMessage(conversation.id, body, replyToId)
                                    },
                                    onDraftChange = { repository.updateDraft(conversation.id, it) },
                                    onToggleReaction = { messageId, emoji ->
                                        repository.toggleReaction(conversation.id, messageId, emoji)
                                    },
                                    onSetPinned = { messageId, pinned ->
                                        repository.setPinned(conversation.id, messageId, pinned)
                                    },
                                    onDeleteMessage = { messageId ->
                                        repository.deleteMessage(conversation.id, messageId)
                                    }
                                )
                            }
                        }

                        AppScreen.Folders -> FoldersScreen(
                            folders = folders,
                            conversations = conversations,
                            onCreate = { navigate(AppScreen.ChatFolderEditor(null)) },
                            onEdit = { id -> navigate(AppScreen.ChatFolderEditor(id)) },
                            onDelete = { id ->
                                chatFoldersStore.delete(id)
                                if (selectedFolderId == id) selectedFolderId = null
                            },
                            onMoveUp = { id -> chatFoldersStore.move(id, -1) },
                            onMoveDown = { id -> chatFoldersStore.move(id, 1) }
                        )

                        is AppScreen.ChatFolderEditor -> {
                            val existing = screen.folderId?.let { id -> folders.firstOrNull { it.id == id } }
                            ChatFolderEditorScreen(
                                folderId = screen.folderId,
                                existing = existing,
                                position = folders.size,
                                conversations = conversations,
                                onBack = { goBack() },
                                onSave = { folder ->
                                    val saved = chatFoldersStore.save(folder)
                                    if (saved != null) goBack()
                                },
                                onDelete = { id ->
                                    chatFoldersStore.delete(id)
                                    if (selectedFolderId == id) selectedFolderId = null
                                    goBack()
                                }
                            )
                        }

                        AppScreen.Showcase -> ExpressiveShowcaseScreen(onBack = { goBack() })

                        AppScreen.Settings -> SettingsScreen(
                            accountKeys = repository.accountKeys,
                            accent = accent,
                            onOpenAppearance = { navigate(AppScreen.Appearance) },
                            onOpenAccountKeys = { navigate(AppScreen.AccountKeys) },
                            onOpenRegistration = { navigate(AppScreen.StandaloneRegistration) },
                            onOpenShowcase = { navigate(AppScreen.Showcase) },
                            onOpenFolders = { navigateTopLevel(AppScreen.Folders) },
                            onOpenStickerTools = { navigate(AppScreen.StickerTools) },
                            onSendTestNotification = {
                                if (PlatformNotifications.permission() == NotificationPermission.NotDetermined) {
                                    PlatformNotifications.requestPermission()
                                }
                                val now = Clock.System.now().toEpochMilliseconds()
                                PlatformNotifications.notify(
                                    DesktopNotification(
                                        id = "test-$now",
                                        conversationId = "alice",
                                        heading = "Alice",
                                        body = "Hey! Notifications are working \uD83D\uDD14",
                                        sentAtMillis = now
                                    )
                                )
                            }
                        )

                        AppScreen.Appearance -> AppearanceScreen(
                            themeMode = themeMode,
                            accent = accent,
                            onThemeModeChange = { mode ->
                                themeMode = mode
                                PlatformSettings.putString(KEY_THEME_MODE, mode.storageKey)
                            },
                            onAccentChange = { color ->
                                accent = color
                                PlatformSettings.putString(KEY_ACCENT, color.storageKey)
                            },
                            onBack = { goBack() }
                        )

                        AppScreen.AccountKeys -> AccountKeysScreen(
                            keys = repository.accountKeys,
                            onBack = { goBack() }
                        )

                        AppScreen.StickerTools -> StickerToolsScreen(
                            store = stickerStore,
                            onBack = { goBack() }
                        )

                        AppScreen.StandaloneRegistration -> StandaloneRegistrationScreen(
                            onBack = { goBack() },
                            onComplete = {
                                repository.startNewChat()
                                navigateTopLevel(AppScreen.Chats)
                            }
                        )
                    }
                }

                if (current.isTopLevel) {
                    ShortNavigationBar {
                        ShortNavigationBarItem(
                            selected = current == AppScreen.Chats,
                            onClick = { navigateTopLevel(AppScreen.Chats) },
                            icon = {
                                SignalIcon(
                                    image = if (current == AppScreen.Chats) Res.drawable.ic_baseline_chat_24 else Res.drawable.ic_outline_chat_24,
                                    contentDescription = "Chats",
                                    tint = LocalContentColor.current
                                )
                            },
                            label = { Text("Chats") }
                        )
                        ShortNavigationBarItem(
                            selected = current == AppScreen.Folders,
                            onClick = { navigateTopLevel(AppScreen.Folders) },
                            icon = {
                                SignalIcon(
                                    image = if (current == AppScreen.Folders) Res.drawable.ic_baseline_folder_24 else Res.drawable.ic_outline_folder_24,
                                    contentDescription = "Folders",
                                    tint = LocalContentColor.current
                                )
                            },
                            label = { Text("Folders") }
                        )
                        ShortNavigationBarItem(
                            selected = current == AppScreen.Showcase,
                            onClick = { navigateTopLevel(AppScreen.Showcase) },
                            icon = {
                                SignalIcon(
                                    image = if (current == AppScreen.Showcase) Res.drawable.ic_baseline_auto_awesome_24 else Res.drawable.ic_outline_auto_awesome_24,
                                    contentDescription = "Components",
                                    tint = LocalContentColor.current
                                )
                            },
                            label = { Text("Components") }
                        )
                        ShortNavigationBarItem(
                            selected = current == AppScreen.Settings,
                            onClick = { navigateTopLevel(AppScreen.Settings) },
                            icon = {
                                SignalIcon(
                                    image = if (current == AppScreen.Settings) Res.drawable.ic_baseline_settings_24 else Res.drawable.ic_outline_settings_24,
                                    contentDescription = "Settings",
                                    tint = LocalContentColor.current
                                )
                            },
                            label = { Text("Settings") }
                        )
                    }
                }
            }
        }
    }
}
