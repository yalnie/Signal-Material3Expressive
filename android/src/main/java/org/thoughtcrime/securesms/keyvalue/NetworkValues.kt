/*
 * Copyright 2026 Molly Instant Messenger
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.keyvalue

import org.signal.storage.keyvalue.KeyValueStore
import org.signal.storage.keyvalue.SignalStoreValues
import org.signal.storage.keyvalue.booleanValue
import org.signal.storage.keyvalue.stringValue
import org.thoughtcrime.securesms.net.ProxyType

class NetworkValues(store: KeyValueStore) : SignalStoreValues(store) {

  companion object {
    const val PROXY_TYPE = "pref_proxy_type"
    const val PROXY_SOCKS_HOST = "pref_proxy_socks_host"
    const val PROXY_SOCKS_PORT = "pref_proxy_socks_port"
    private const val NETWORK_CONFIG_SEEN = "pref_network_config_seen"
  }

  override fun onFirstEverAppLaunch() = Unit

  override val keysToIncludeInBackup: List<String>
    get() = listOf(
      PROXY_TYPE,
      PROXY_SOCKS_HOST,
      PROXY_SOCKS_PORT,
      NETWORK_CONFIG_SEEN
    )

  var proxyType: ProxyType
    get() = ProxyType.fromCode(getString(PROXY_TYPE, null))
    set(value) = putString(PROXY_TYPE, value.code)

  var proxySocksHost: String by stringValue(PROXY_SOCKS_HOST, "localhost")
  var proxySocksPort: String by stringValue(PROXY_SOCKS_PORT, "9050")
  var hasSeenNetworkConfig: Boolean by booleanValue(NETWORK_CONFIG_SEEN, true)
}
