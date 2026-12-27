/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import org.signal.core.ui.R as CoreUiR
import org.signal.core.ui.compose.split.ListNavKey
import org.thoughtcrime.securesms.R

/**
 * Main activity tabs (chat, stories, calls) that the user can select between. This is basically tied to something we can show in the 'list'
 * panel of the main activity.
 */
@Serializable
enum class MainListRoute(
  @get:StringRes val label: Int,
  @get:DrawableRes val icon: Int,
  @get:DrawableRes val selectedIcon: Int,
  @get:StringRes val contentDescription: Int = label
) : ListNavKey {
  Chats(
    label = R.string.ConversationListTabs__chats,
    icon = CoreUiR.drawable.symbol_chat_24,
    selectedIcon = CoreUiR.drawable.symbol_chat_fill_24
  ),
  Archive(
    label = R.string.ConversationListTabs__chats,
    icon = CoreUiR.drawable.symbol_chat_24,
    selectedIcon = CoreUiR.drawable.symbol_chat_fill_24
  ),
  Calls(
    label = R.string.ConversationListTabs__calls,
    icon = CoreUiR.drawable.symbol_phone_24,
    selectedIcon = CoreUiR.drawable.symbol_phone_fill_24
  ),
  Stories(
    label = R.string.ConversationListTabs__stories,
    icon = CoreUiR.drawable.symbol_stories_24,
    selectedIcon = CoreUiR.drawable.symbol_stories_fill_24
  );

  val isChatsTab: Boolean
    get() = this == Chats || this == Archive

  /**
   * The tab this list location is displayed under. The archive is a list pushed onto the chats stack
   * rather than a tab of its own.
   */
  val tab: MainListRoute
    get() = if (isChatsTab) Chats else this
}
