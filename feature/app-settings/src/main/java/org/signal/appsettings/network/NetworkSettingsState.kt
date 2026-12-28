/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.network

enum class NetworkProxyType(val code: String) {
  NONE("none"),
  SOCKS5("socks5");

  companion object {
    fun fromCode(code: String?): NetworkProxyType = entries.firstOrNull { it.code == code } ?: NONE
  }
}

enum class ConnectionTestState {
  IDLE,
  TESTING,
  SUCCESS,
  FAILURE
}

enum class NetworkSettingsDialog {
  NONE,
  EDIT_HOST,
  EDIT_PORT
}

enum class NetworkDialogError {
  INVALID_HOST,
  INVALID_PORT
}

data class NetworkSettingsState(
  val proxyType: NetworkProxyType = NetworkProxyType.NONE,
  val socksHost: String = "127.0.0.1",
  val socksPort: String = "9050",
  val connectionTest: ConnectionTestState = ConnectionTestState.IDLE,
  val dialog: NetworkSettingsDialog = NetworkSettingsDialog.NONE,
  val dialogError: NetworkDialogError? = null
)
