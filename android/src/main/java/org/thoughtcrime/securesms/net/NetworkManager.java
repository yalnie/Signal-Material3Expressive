package org.thoughtcrime.securesms.net;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;

import org.signal.core.util.ThreadUtil;
import org.signal.core.util.logging.Log;

import java.util.Objects;

/**
 * Owns the user-selected Network settings (none / manual SOCKS5).
 */
public class NetworkManager {

  private static final String TAG = Log.tag(NetworkManager.class);

  public static final int DEFAULT_SOCKS_PORT = 9050;

  private ProxyType proxyType;

  private String proxySocksHost;
  private int    proxySocksPort;

  private SocksProxy existingProxy;

  private NetworkManager() {
    this.proxyType      = ProxyType.NONE;
    this.proxySocksHost = SocksProxy.LOCAL_HOST;
    this.proxySocksPort = DEFAULT_SOCKS_PORT;
  }

  @NonNull
  public static NetworkManager create(@NonNull Context context) {
    return new NetworkManager();
  }

  public void setNetworkEnabled(boolean enabled) {
    Networking.setEnabled(enabled);
  }

  public boolean isProxyEnabled() {
    return proxyType != ProxyType.NONE;
  }

  public synchronized void setProxyChoice(ProxyType type) {
    proxyType = type;
  }

  public void setProxySocksPort(int port) {
    proxySocksPort = SocksProxy.isValidPort(port) ? port : DEFAULT_SOCKS_PORT;
  }

  public void setProxySocksHost(String host) {
    if (host == null || host.trim().isEmpty() || "localhost".equalsIgnoreCase(host.trim())) {
      host = SocksProxy.LOCAL_HOST;
    }
    proxySocksHost = host.trim();
  }

  public String getDefaultProxySocksHost() {
    return SocksProxy.LOCAL_HOST;
  }

  public int getDefaultProxySocksPort() {
    return DEFAULT_SOCKS_PORT;
  }

  public boolean applyProxyConfig() {
    SocksProxy newProxy;

    if (proxyType == ProxyType.SOCKS5) {
      if (!SocksProxy.isValidHost(proxySocksHost) || !SocksProxy.isValidPort(proxySocksPort)) {
        Log.w(TAG, "Ignoring invalid SOCKS5 proxy configuration: " + proxySocksHost + ":" + proxySocksPort);
        newProxy = null;
      } else {
        newProxy = new SocksProxy(proxySocksHost, proxySocksPort);
      }
    } else {
      newProxy = null;
    }

    return configureProxy(newProxy);
  }

  private synchronized boolean configureProxy(@Nullable SocksProxy newProxy) {
    if (!hasProxyChanged(existingProxy, newProxy)) {
      return false;
    }

    Networking.setSocksProxy(newProxy);
    existingProxy = newProxy;

    if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
      // ProxyController must be touched on the main thread, and it can throw if the WebView engine
      // has not been initialized yet, so never let a WebView proxy update break app networking.
      ThreadUtil.postToMain(() -> {
        try {
          if (newProxy != null) {
            String newProxyUrl = newProxy.getUrl();
            if (newProxyUrl == null) {
              newProxyUrl = "socks://proxy.invalid";
            }
            final ProxyConfig proxyConfig = new ProxyConfig.Builder()
                                                           .addProxyRule(newProxyUrl)
                                                           .build();
            ProxyController.getInstance().setProxyOverride(proxyConfig, Runnable::run, this::onProxyOverrideComplete);
          } else {
            ProxyController.getInstance().clearProxyOverride(Runnable::run, this::onProxyOverrideComplete);
          }
        } catch (Throwable t) {
          Log.w(TAG, "Unable to update WebView proxy override", t);
        }
      });
    }

    return true;
  }

  private void onProxyOverrideComplete() {
    Log.d(TAG, "onProxyOverrideComplete");
  }

  private static boolean hasProxyChanged(SocksProxy existingProxy, SocksProxy newProxy) {
    return !Objects.equals(existingProxy, newProxy);
  }
}
