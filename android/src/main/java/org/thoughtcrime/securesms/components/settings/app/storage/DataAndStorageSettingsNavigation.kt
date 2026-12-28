/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.settings.app.storage

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.signal.appsettings.routes.AppSettingsNavigationEvent
import org.signal.appsettings.routes.AppSettingsRoute
import org.signal.appsettings.routes.navigateBack
import org.signal.core.ui.compose.split.detailEntry
import org.thoughtcrime.securesms.components.settings.app.AutofillDisabled
import org.thoughtcrime.securesms.components.settings.app.data.DataAndStorageSettingsEntry
import org.thoughtcrime.securesms.components.settings.app.network.NetworkSettingsEntry

/**
 * Registers the routes within the data and storage section of app settings.
 */
fun EntryProviderScope<NavKey>.registerDataAndStorageRoutes(parentEventEmitter: (AppSettingsNavigationEvent) -> Unit) {
  detailEntry<AppSettingsRoute.NetworkRoute> {
    NetworkSettingsEntry(onNavigateBack = { parentEventEmitter.navigateBack() })
  }

  detailEntry<AppSettingsRoute.DataAndStorageRoute.DataAndStorage> {
    DataAndStorageSettingsEntry(parentEventEmitter = parentEventEmitter)
  }

  detailEntry<AppSettingsRoute.DataAndStorageRoute.Storage> {
    ManageStorageSettingsEntry(parentEventEmitter = parentEventEmitter)
  }

  detailEntry<AppSettingsRoute.DataAndStorageRoute.Proxy> {
    NetworkSettingsEntry(onNavigateBack = { parentEventEmitter.navigateBack() })
  }

  detailEntry<AppSettingsRoute.DataAndStorageRoute.KeepMessages> {
    KeepMessagesSettingsEntry(parentEventEmitter = parentEventEmitter)
  }

  detailEntry<AppSettingsRoute.DataAndStorageRoute.ChatLengthLimit> {
    AutofillDisabled()
    ChatLengthLimitSettingsEntry(parentEventEmitter = parentEventEmitter)
  }
}
