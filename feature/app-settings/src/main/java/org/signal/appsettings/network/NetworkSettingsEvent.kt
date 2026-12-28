/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.network

sealed interface NetworkSettingsEvent {
  data object ScreenResumed : NetworkSettingsEvent
  data object NavigateBackClicked : NetworkSettingsEvent
  data class ProxyTypeSelected(val type: NetworkProxyType) : NetworkSettingsEvent
  data object CheckConnectionClicked : NetworkSettingsEvent
  data object HostRowClicked : NetworkSettingsEvent
  data object PortRowClicked : NetworkSettingsEvent
  data class HostConfirmed(val host: String) : NetworkSettingsEvent
  data class PortConfirmed(val port: String) : NetworkSettingsEvent
  data object DialogDismissed : NetworkSettingsEvent
  data object OpenOrbotClicked : NetworkSettingsEvent
  data object GetOrbotClicked : NetworkSettingsEvent
}
