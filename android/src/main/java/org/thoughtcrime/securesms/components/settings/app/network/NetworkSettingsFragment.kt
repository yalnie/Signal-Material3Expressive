/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.settings.app.network

import androidx.compose.runtime.Composable
import org.signal.core.ui.compose.ComposeFragment

class NetworkSettingsFragment : ComposeFragment() {
  @Composable
  override fun FragmentContent() {
    NetworkSettingsEntry(onNavigateBack = { requireActivity().onBackPressedDispatcher.onBackPressed() })
  }
}
