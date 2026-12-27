/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.push

import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.gcm.FcmFetchManager
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.PushService
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage

class UnifiedPushService : PushService() {

  override fun onNewEndpoint(endpoint: PushEndpoint, instance: String) {
    Log.i(TAG, "Registered UnifiedPush endpoint for instance $instance")
  }

  override fun onMessage(message: PushMessage, instance: String) {
    Log.i(TAG, "Received UnifiedPush message for instance $instance")
    FcmFetchManager.enqueueFetch(applicationContext, true)
  }

  override fun onRegistrationFailed(reason: FailedReason, instance: String) {
    Log.w(TAG, "UnifiedPush registration failed: $reason")
  }

  override fun onUnregistered(instance: String) {
    Log.i(TAG, "Unregistered UnifiedPush instance $instance")
  }

  override fun onTempUnavailable(instance: String) {
    Log.w(TAG, "UnifiedPush distributor temporarily unavailable for instance $instance")
    FcmFetchManager.enqueueFetch(applicationContext, false)
  }

  companion object {
    private val TAG = Log.tag(UnifiedPushService::class)
  }
}
