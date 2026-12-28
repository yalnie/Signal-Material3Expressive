package org.thoughtcrime.securesms.net

import okhttp3.Dns
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicLong
import javax.net.SocketFactory
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.push.SignalServiceNetworkAccess

object Networking {

  private val TAG = Log.tag(Networking::class)

  @Volatile
  @JvmStatic
  var isEnabled: Boolean = true

  @JvmStatic
  val socketFactory: SocketFactory = ProxySocketFactory {
    ensureNetworkEnabled()
    proxy.also { validateProxyAddress(it) }
  }

  @Volatile
  @JvmStatic
  var socksProxy: SocksProxy? = null

  /**
   * A SOCKS [Proxy] instance pointing to the "discard" service on localhost (port 9),
   * effectively a black hole for outgoing network traffic.
   */
  @JvmStatic
  val DUMMY_PROXY = Proxy(Proxy.Type.SOCKS, InetSocketAddress.createUnresolved("127.0.0.1", 9))

  /**
   * Retrieves the current proxy configuration.
   *
   * It checks if a proxy is configured and attempts to create a [Proxy] instance
   * using the specified socket address. If the address is invalid or unavailable,
   * it defaults to [DUMMY_PROXY] to prevent IP leaks.
   *
   * If no proxy is configured, it returns [Proxy.NO_PROXY] to indicate direct
   * connection without a proxy.
   */
  @JvmStatic
  val proxy: Proxy
    get() {
      val currentSocksProxy = socksProxy ?: return Proxy.NO_PROXY
      return currentSocksProxy.makeProxy() ?: DUMMY_PROXY
    }

  @JvmStatic
  val proxySelectorForSocks = object : ProxySelector() {
    private val systemDefault = getDefault()

    override fun select(uri: URI?): List<Proxy> {
      return if (socksProxy != null) {
        // Do not chain to system proxy if SOCKS proxy is selected
        listOf(Proxy.NO_PROXY)
      } else {
        systemDefault.select(uri)
      }
    }

    override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) =
      systemDefault.connectFailed(uri, sa, ioe)
  }

  @JvmStatic
  val dns: Dns = DnsProxyAware()

  private fun ensureNetworkEnabled() {
    if (!isEnabled) throw IOException("Network is disabled")
  }

  private fun validateProxyAddress(proxy: Proxy) {
    if (proxy == DUMMY_PROXY) throw IOException("Proxy socket address not available yet")
  }

  private class DnsProxyAware : Dns {
    private val cloudflare: Dns = DohClient("https://1.1.1.1/dns-query", socketFactory, proxySelectorForSocks)
    private val quad9: Dns = DohClient("https://9.9.9.9/dns-query", socketFactory, proxySelectorForSocks)
    private val dohDnsResolver: Dns = SequentialDns(cloudflare, quad9)
    private val fallbackDns: Dns = object : Dns {
      override fun lookup(hostname: String): List<InetAddress> = SignalServiceNetworkAccess.DNS.lookup(hostname)
    }

    /** DoH endpoints can be blocked on some networks. Avoid stalling every lookup once that happens. */
    private val dohRetryAfterMs = AtomicLong(0)

    override fun lookup(hostname: String): List<InetAddress> {
      ensureNetworkEnabled()

      if (socksProxy == null) {
        return SignalServiceNetworkAccess.DNS.lookup(hostname)
      }

      val now = System.currentTimeMillis()
      if (now >= dohRetryAfterMs.get()) {
        try {
          val addresses = dohDnsResolver.lookup(hostname)
          if (addresses.isNotEmpty()) {
            return addresses
          }
        } catch (e: Exception) {
          Log.w(TAG, "Encrypted DNS lookup failed for $hostname; falling back to regular DNS.", e)
          dohRetryAfterMs.set(now + DOH_RETRY_BACKOFF_MS)
        }
      }

      return try {
        fallbackDns.lookup(hostname)
      } catch (e: UnknownHostException) {
        // If the regular resolver is unavailable too, give encrypted DNS another try next time.
        dohRetryAfterMs.set(0)
        throw e
      }
    }

    companion object {
      private const val DOH_RETRY_BACKOFF_MS = 5 * 60 * 1000L
    }
  }
}
