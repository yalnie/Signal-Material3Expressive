/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.settings.app.network

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.signal.appsettings.network.NetworkProxyType
import org.signal.appsettings.network.NetworkSettingsController
import org.signal.appsettings.network.NetworkSettingsScreen
import org.signal.appsettings.network.NetworkSettingsViewModel
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.net.NetworkManager
import org.thoughtcrime.securesms.net.ProxyType
import org.thoughtcrime.securesms.net.SocksProxy
import org.thoughtcrime.securesms.util.SignalProxyUtil
import java.util.concurrent.TimeUnit

private class AndroidNetworkSettingsController(context: Context) : NetworkSettingsController {

  private val context: Context = context.applicationContext
  private val networkManager: NetworkManager = AppDependencies.networkManager

  override fun getProxyType(): NetworkProxyType {
    return when (SignalStore.network.proxyType) {
      ProxyType.NONE -> NetworkProxyType.NONE
      ProxyType.ORBOT -> NetworkProxyType.ORBOT
      ProxyType.SOCKS5 -> NetworkProxyType.SOCKS5
    }
  }

  override fun getSocksHost(): String {
    val stored = SignalStore.network.proxySocksHost
    return if (stored.isBlank() || stored.equals("localhost", ignoreCase = true)) SocksProxy.LOCAL_HOST else stored
  }

  override fun getSocksPort(): String = SignalStore.network.proxySocksPort

  override fun isOrbotAvailable(): Boolean = networkManager.isOrbotAvailable()

  override fun isOrbotRunning(): Boolean = networkManager.isOrbotRunning()

  override fun setProxyType(type: NetworkProxyType) {
    val stored = when (type) {
      NetworkProxyType.NONE -> ProxyType.NONE
      NetworkProxyType.ORBOT -> ProxyType.ORBOT
      NetworkProxyType.SOCKS5 -> ProxyType.SOCKS5
    }
    SignalStore.network.proxyType = stored
    SignalStore.network.hasSeenNetworkConfig = true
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
    return try {
      SignalProxyUtil.testWebsocketConnection(TimeUnit.SECONDS.toMillis(10))
    } catch (e: Exception) {
      false
    }
  }

  override fun openOrbot(): Boolean = networkManager.openOrbot()

  override fun openOrbotInstall(): Boolean {
    val installIntent = networkManager.getOrbotInstallIntent()
    return try {
      if (installIntent != null) {
        context.startActivity(installIntent)
        true
      } else {
        openOrbotWebsite()
      }
    } catch (e: ActivityNotFoundException) {
      openOrbotWebsite()
    }
  }

  private fun openOrbotWebsite(): Boolean {
    return try {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://orbot.app/download")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      true
    } catch (e: ActivityNotFoundException) {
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
}

@Composable
fun NetworkSettingsEntry(onNavigateBack: () -> Unit) {
  val context = LocalContext.current
  val viewModel: NetworkSettingsViewModel = viewModel {
    NetworkSettingsViewModel(AndroidNetworkSettingsController(context), onNavigateBack)
  }
  val state by viewModel.state.collectAsStateWithLifecycle()

  NetworkSettingsScreen(
    state = state,
    onEvent = viewModel::onEvent
  )
}
