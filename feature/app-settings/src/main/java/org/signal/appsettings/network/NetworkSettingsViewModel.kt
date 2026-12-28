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
import org.signal.core.util.logging.Log

/**
 * Drives [NetworkSettingsScreen]. Network access is supplied by the host so this module stays free of
 * Android networking/WebView dependencies.
 */
interface NetworkSettingsController {
  fun getProxyType(): NetworkProxyType
  fun getSocksHost(): String
  fun getSocksPort(): String
  fun isOrbotAvailable(): Boolean
  fun isOrbotRunning(): Boolean
  fun setProxyType(type: NetworkProxyType)
  fun setSocksHost(host: String): Boolean
  fun setSocksPort(port: String): Boolean
  fun applyProxyAndRestartNetwork()
  fun testConnection(): Boolean
  fun openOrbot(): Boolean
  fun openOrbotInstall(): Boolean
  fun isValidHost(host: String): Boolean
  fun isValidPort(port: String): Int?
}

class NetworkSettingsViewModel(
  private val controller: NetworkSettingsController,
  private val onNavigateBack: () -> Unit
) : ViewModel() {

  companion object {
    private val TAG = Log.tag(NetworkSettingsViewModel::class)
  }

  private val _state = MutableStateFlow(NetworkSettingsState())
  val state: StateFlow<NetworkSettingsState> = _state.asStateFlow()

  private var pendingOrbotSelection = false

  init {
    viewModelScope.launch { refreshAsync() }
  }

  fun onEvent(event: NetworkSettingsEvent) {
    when (event) {
      NetworkSettingsEvent.ScreenResumed -> viewModelScope.launch { onScreenResumed() }
      NetworkSettingsEvent.NavigateBackClicked -> onNavigateBack()
      is NetworkSettingsEvent.ProxyTypeSelected -> viewModelScope.launch { onProxyTypeSelected(event.type) }
      NetworkSettingsEvent.CheckConnectionClicked -> viewModelScope.launch { checkConnection() }
      NetworkSettingsEvent.HostRowClicked -> _state.update { it.copy(dialog = NetworkSettingsDialog.EDIT_HOST, dialogError = null) }
      NetworkSettingsEvent.PortRowClicked -> _state.update { it.copy(dialog = NetworkSettingsDialog.EDIT_PORT, dialogError = null) }
      is NetworkSettingsEvent.HostConfirmed -> viewModelScope.launch { confirmHost(event.host) }
      is NetworkSettingsEvent.PortConfirmed -> viewModelScope.launch { confirmPort(event.port) }
      NetworkSettingsEvent.DialogDismissed -> {
        pendingOrbotSelection = false
        _state.update { it.copy(dialog = NetworkSettingsDialog.NONE, dialogError = null) }
      }
      NetworkSettingsEvent.OpenOrbotClicked -> viewModelScope.launch { openOrbot() }
      NetworkSettingsEvent.GetOrbotClicked -> openOrbotInstall()
    }
  }

  private suspend fun onScreenResumed() {
    val orbotRunning = checkOrbotRunning()
    if (pendingOrbotSelection && orbotRunning) {
      pendingOrbotSelection = false
      applyProxyType(NetworkProxyType.ORBOT)
      return
    }
    refreshAsync(orbotRunning)
  }

  private suspend fun refreshAsync(orbotRunning: Boolean? = null) {
    val running = orbotRunning ?: checkOrbotRunning()
    val snapshot = withContext(Dispatchers.IO) {
      Snapshot(
        proxyType = controller.getProxyType(),
        socksHost = controller.getSocksHost(),
        socksPort = controller.getSocksPort(),
        orbotAvailable = controller.isOrbotAvailable()
      )
    }
    _state.update {
      it.copy(
        proxyType = snapshot.proxyType,
        socksHost = snapshot.socksHost,
        socksPort = snapshot.socksPort,
        orbotAvailable = snapshot.orbotAvailable,
        orbotRunning = running
      )
    }
  }

  private suspend fun checkOrbotRunning(): Boolean {
    return withContext(Dispatchers.IO) {
      controller.isOrbotAvailable() && controller.isOrbotRunning()
    }
  }

  private suspend fun onProxyTypeSelected(type: NetworkProxyType) {
    when (type) {
      NetworkProxyType.NONE,
      NetworkProxyType.SOCKS5 -> {
        pendingOrbotSelection = false
        applyProxyType(type)
      }

      NetworkProxyType.ORBOT -> {
        if (!controller.isOrbotAvailable()) {
          _state.update { it.copy(dialog = NetworkSettingsDialog.ORBOT_MISSING, dialogError = null) }
        } else if (checkOrbotRunning()) {
          pendingOrbotSelection = false
          applyProxyType(NetworkProxyType.ORBOT)
        } else {
          pendingOrbotSelection = true
          _state.update { it.copy(dialog = NetworkSettingsDialog.ORBOT_NOT_RUNNING, dialogError = null, orbotRunning = false) }
        }
      }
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
        dialogError = null,
        orbotRunning = if (type == NetworkProxyType.ORBOT) true else it.orbotRunning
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
      Snapshot(controller.getProxyType(), controller.getSocksHost(), controller.getSocksPort(), controller.isOrbotAvailable())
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

  private suspend fun openOrbot() {
    if (!controller.isOrbotAvailable()) {
      _state.update { it.copy(dialog = NetworkSettingsDialog.ORBOT_MISSING, dialogError = null) }
      return
    }
    pendingOrbotSelection = true
    _state.update { it.copy(dialog = NetworkSettingsDialog.NONE, dialogError = null) }
    if (!controller.openOrbot()) {
      pendingOrbotSelection = false
      _state.update { it.copy(dialog = NetworkSettingsDialog.ORBOT_MISSING, dialogError = null) }
    }
  }

  private fun openOrbotInstall() {
    _state.update { it.copy(dialog = NetworkSettingsDialog.NONE, dialogError = null) }
    if (!controller.openOrbotInstall()) {
      Log.w(TAG, "Unable to open Orbot install page")
    }
  }

  private data class Snapshot(
    val proxyType: NetworkProxyType,
    val socksHost: String,
    val socksPort: String,
    val orbotAvailable: Boolean
  )
}
