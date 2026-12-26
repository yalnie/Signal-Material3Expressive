/*
 * Copyright 2024 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.billing

import android.content.Context
import androidx.fragment.app.Fragment

/**
 * Google Play Billing was removed from this fork, so there is no Play subscription to manage.
 * Kept as a no-op so existing backup screens keep compiling without any Google dependencies.
 */
@Suppress("UNUSED_PARAMETER")
fun Fragment.launchManageBackupsSubscription() = Unit

/** Suspend variant kept for call sites that pass a Context explicitly. */
@Suppress("UNUSED_PARAMETER")
suspend fun launchManageBackupsSubscription(context: Context) = Unit
