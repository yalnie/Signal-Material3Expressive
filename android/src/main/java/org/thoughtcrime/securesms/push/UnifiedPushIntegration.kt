/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.push

import android.content.Context
import org.signal.appsettings.notifications.PushService
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.unifiedpush.android.connector.UnifiedPush

object UnifiedPushIntegration {

  @JvmStatic
  fun isAvailable(context: Context): Boolean {
    return UnifiedPush.getDistributors(context).isNotEmpty()
  }

  @JvmStatic
  fun register(context: Context): Boolean {
    val distributors = UnifiedPush.getDistributors(context)
    if (distributors.isEmpty()) {
      return false
    }

    if (UnifiedPush.getAckDistributor(context) == null) {
      UnifiedPush.saveDistributor(context, distributors.first())
    }

    UnifiedPush.register(context, messageForDistributor = "Signal")
    return true
  }

  @JvmStatic
  fun unregister(context: Context) {
    UnifiedPush.unregister(context)
  }

  @JvmStatic
  fun reRegisterIfNeeded(context: Context) {
    if (SignalStore.settings.pushService == PushService.UNIFIED_PUSH.name && UnifiedPush.getAckDistributor(context) != null) {
      UnifiedPush.register(context, messageForDistributor = "Signal")
    }
  }
}
