/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.expressive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.signal.expressive.SignalExpressiveApp

/**
 * Hosts the Kotlin Multiplatform / Material 3 Expressive shared client inside Signal Android.
 *
 * The shared `:common` module provides the expressive design system as well as the features
 * ported from Signal Desktop (chat folders, standalone registration, account keys and the
 * expressive component showcase). Signal Android itself picks up the expressive theme through
 * [org.signal.core.ui.compose.theme.SignalTheme].
 *
 * Launch it with:
 * `adb shell am start -a android.intent.action.VIEW -d "sgnl://expressive"`
 */
class ExpressiveHubActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SignalExpressiveApp()
    }
  }
}
