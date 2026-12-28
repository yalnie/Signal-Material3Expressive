/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Drives [NetworkSettingsScreen]. Network access is supplied by the host so this module stays free of
 * Android networking/WebView dependencies.
 */
interface NetworkSettingsController {
  fun getProxyType(): NetworkProxyType
  fun getSocksHost(): String
  fun getSocksPort(): String
  fun setProxyType(type: NetworkProxyType)
  fun setSocksHost(host: String): Boolean
  fun setSocksPort(port: String): Boolean
  fun applyProxyAndRestartNetwork()
  fun testConnection(): Boolean
  fun isValidHost(host: String): Boolean
  fun isValidPort(port: String): Int?
}

class NetworkSettingsViewModel(
  private val controller: NetworkSettingsController,
  private val onNavigateBack: () -> Unit
) : ViewModel() {

  private val _state = MutableStateFlow(NetworkSettingsState())
  val state: StateFlow<NetworkSettingsState> = _state.asStateFlow()

  init {
    viewModelScope.launch { refreshAsync() }
  }

  fun onEvent(event: NetworkSettingsEvent) {
    when (event) {
      NetworkSettingsEvent.ScreenResumed -> viewModelScope.launch { refreshAsync() }
      NetworkSettingsEvent.NavigateBackClicked -> onNavigateBack()
      is NetworkSettingsEvent.ProxyTypeSelected -> viewModelScope.launch { applyProxyType(event.type) }
      NetworkSettingsEvent.CheckConnectionClicked -> viewModelScope.launch { checkConnection() }
      NetworkSettingsEvent.HostRowClicked -> _state.update { it.copy(dialog = NetworkSettingsDialog.EDIT_HOST, dialogError = null) }
      NetworkSettingsEvent.PortRowClicked -> _state.update { it.copy(dialog = NetworkSettingsDialog.EDIT_PORT, dialogError = null) }
      is NetworkSettingsEvent.HostConfirmed -> viewModelScope.launch { confirmHost(event.host) }
      is NetworkSettingsEvent.PortConfirmed -> viewModelScope.launch { confirmPort(event.port) }
      NetworkSettingsEvent.DialogDismissed -> _state.update { it.copy(dialog = NetworkSettingsDialog.NONE, dialogError = null) }
    }
  }

  private suspend fun refreshAsync() {
    val snapshot = withContext(Dispatchers.IO) {
      Snapshot(
        proxyType = controller.getProxyType(),
        socksHost = controller.getSocksHost(),
        socksPort = controller.getSocksPort()
      )
    }
    _state.update {
      it.copy(
        proxyType = snapshot.proxyType,
        socksHost = snapshot.socksHost,
        socksPort = snapshot.socksPort
      )
    }
  }

  private suspend fun applyProxyType(type: NetworkProxyType) {
    withContext(Dispatchers.IO) {
      controller.setProxyType(type)
      controller.applyProxyAndRestartNetwork()
    }
    _state.update {
      it.copy(
        proxyType = type,
        connectionTest = ConnectionTestState.IDLE,
        dialog = NetworkSettingsDialog.NONE,
        dialogError = null
      )
    }
  }

  private suspend fun confirmHost(host: String) {
    val trimmed = host.trim()
    val valid = trimmed.isEmpty() || controller.isValidHost(trimmed)
    if (!valid) {
      _state.update { it.copy(dialogError = NetworkDialogError.INVALID_HOST) }
      return
    }
    val applied = withContext(Dispatchers.IO) { controller.setSocksHost(trimmed) }
    if (!applied) {
      _state.update { it.copy(dialogError = NetworkDialogError.INVALID_HOST) }
      return
    }
    applySocksChange()
  }

  private suspend fun confirmPort(port: String) {
    val trimmed = port.trim()
    val valid = trimmed.isEmpty() || controller.isValidPort(trimmed) != null
    if (!valid) {
      _state.update { it.copy(dialogError = NetworkDialogError.INVALID_PORT) }
      return
    }
    val applied = withContext(Dispatchers.IO) { controller.setSocksPort(trimmed) }
    if (!applied) {
      _state.update { it.copy(dialogError = NetworkDialogError.INVALID_PORT) }
      return
    }
    applySocksChange()
  }

  private suspend fun applySocksChange() {
    val snapshot = withContext(Dispatchers.IO) {
      if (controller.getProxyType() == NetworkProxyType.SOCKS5) {
        controller.applyProxyAndRestartNetwork()
      }
      Snapshot(controller.getProxyType(), controller.getSocksHost(), controller.getSocksPort())
    }
    _state.update {
      it.copy(
        proxyType = snapshot.proxyType,
        socksHost = snapshot.socksHost,
        socksPort = snapshot.socksPort,
        dialog = NetworkSettingsDialog.NONE,
        dialogError = null,
        connectionTest = ConnectionTestState.IDLE
      )
    }
  }

  private suspend fun checkConnection() {
    _state.update { it.copy(connectionTest = ConnectionTestState.TESTING) }
    val success = withContext(Dispatchers.IO) {
      if (controller.getProxyType() != NetworkProxyType.NONE) {
        controller.applyProxyAndRestartNetwork()
      }
      controller.testConnection()
    }
    _state.update {
      it.copy(connectionTest = if (success) ConnectionTestState.SUCCESS else ConnectionTestState.FAILURE)
    }
  }

  private data class Snapshot(
    val proxyType: NetworkProxyType,
    val socksHost: String,
    val socksPort: String
  )
}
