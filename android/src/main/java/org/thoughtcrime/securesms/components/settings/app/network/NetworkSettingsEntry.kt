/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.settings.app.network

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.signal.appsettings.network.NetworkProxyType
import org.signal.appsettings.network.NetworkSettingsController
import org.signal.appsettings.network.NetworkSettingsScreen
import org.signal.appsettings.network.NetworkSettingsViewModel
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.net.NetworkManager
import org.thoughtcrime.securesms.net.Networking
import org.thoughtcrime.securesms.net.ProxyType
import org.thoughtcrime.securesms.net.SocksProxy
import org.whispersystems.signalservice.api.websocket.WebSocketConnectionState
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

private class AndroidNetworkSettingsController : NetworkSettingsController {

  private val networkManager: NetworkManager = AppDependencies.networkManager

  override fun getProxyType(): NetworkProxyType {
    return when (SignalStore.network.proxyType) {
      ProxyType.NONE -> NetworkProxyType.NONE
      ProxyType.SOCKS5 -> NetworkProxyType.SOCKS5
    }
  }

  override fun getSocksHost(): String {
    val stored = SignalStore.network.proxySocksHost
    return if (stored.isBlank() || stored.equals("localhost", ignoreCase = true)) SocksProxy.LOCAL_HOST else stored
  }

  override fun getSocksPort(): String = SignalStore.network.proxySocksPort

  override fun setProxyType(type: NetworkProxyType) {
    val stored = when (type) {
      NetworkProxyType.NONE -> ProxyType.NONE
      NetworkProxyType.SOCKS5 -> ProxyType.SOCKS5
    }
    SignalStore.network.proxyType = stored
    networkManager.setProxyChoice(stored)
  }

  override fun setSocksHost(host: String): Boolean {
    val normalized = if (host.isBlank() || host.equals("localhost", ignoreCase = true)) SocksProxy.LOCAL_HOST else host.trim()
    if (!isValidHost(normalized)) {
      return false
    }
    SignalStore.network.proxySocksHost = normalized
    networkManager.setProxySocksHost(normalized)
    return true
  }

  override fun setSocksPort(port: String): Boolean {
    val parsed = if (port.isBlank()) networkManager.defaultProxySocksPort else port.trim().toIntOrNull() ?: return false
    if (!SocksProxy.isValidPort(parsed)) {
      return false
    }
    SignalStore.network.proxySocksPort = parsed.toString()
    networkManager.setProxySocksPort(parsed)
    return true
  }

  override fun applyProxyAndRestartNetwork() {
    networkManager.setNetworkEnabled(true)
    networkManager.applyProxyConfig()
    AppDependencies.resetNetwork()
    AppDependencies.startNetwork()
  }

  override fun testConnection(): Boolean {
    if (getProxyType() == NetworkProxyType.SOCKS5 && !isSocksProxyReachable()) {
      return false
    }

    val connectionTestWebSocket = AppDependencies.newConnectionTestWebSocket()
    return try {
      val state: WebSocketConnectionState = connectionTestWebSocket.connect()
        .filter {
          it == WebSocketConnectionState.CONNECTED ||
            it == WebSocketConnectionState.FAILED ||
            it == WebSocketConnectionState.AUTHENTICATION_FAILED ||
            it == WebSocketConnectionState.REMOTE_DEPRECATED
        }
        .timeout(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .blockingFirst(WebSocketConnectionState.FAILED)
      state == WebSocketConnectionState.CONNECTED
    } catch (e: Exception) {
      false
    } finally {
      connectionTestWebSocket.shutdown()
    }
  }

  /** Fail immediately when the configured SOCKS5 endpoint is not accepting connections. */
  private fun isSocksProxyReachable(): Boolean {
    val socksProxy = Networking.socksProxy ?: return false
    return try {
      Socket().use { socket ->
        socket.connect(InetSocketAddress(socksProxy.host, socksProxy.port), PROXY_CONNECT_TIMEOUT_MS)
      }
      true
    } catch (e: IOException) {
      false
    }
  }

  override fun isValidHost(host: String): Boolean {
    val trimmed = host.trim()
    return trimmed.isNotEmpty() && !trimmed.contains("://") && !trimmed.any(Char::isWhitespace) && SocksProxy.isValidHost(trimmed)
  }

  override fun isValidPort(port: String): Int? {
    return port.trim().toIntOrNull()?.takeIf { SocksProxy.isValidPort(it) }
  }

  companion object {
    private const val PROXY_CONNECT_TIMEOUT_MS = 3000
    private const val TEST_TIMEOUT_SECONDS = 10L
  }
}

@Composable
fun NetworkSettingsEntry(onNavigateBack: () -> Unit) {
  val viewModel: NetworkSettingsViewModel = viewModel {
    NetworkSettingsViewModel(AndroidNetworkSettingsController(), onNavigateBack)
  }
  val state by viewModel.state.collectAsStateWithLifecycle()

  NetworkSettingsScreen(
    state = state,
    onEvent = viewModel::onEvent
  )
}
