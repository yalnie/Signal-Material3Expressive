package org.thoughtcrime.securesms.net;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;

import org.signal.core.util.ThreadUtil;
import org.signal.core.util.logging.Log;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;

import info.guardianproject.netcipher.proxy.OrbotHelper;

/**
 * Owns the user-selected Network settings (none / Orbot / manual SOCKS5).
 *
 * Modern Orbot (17+) no longer exposes a broadcast receiver that third-party apps can use to start it,
 * and it no longer sends its legacy status broadcasts. We therefore detect the installed app via
 * PackageManager, use its documented loopback SOCKS port (9050), and let the user start Orbot from its
 * own UI when needed.
 */
public class NetworkManager {

  private static final String TAG = Log.tag(NetworkManager.class);

  public static final String  ORBOT_PACKAGE = "org.torproject.android";
  public static final String  ORBOT_HOST    = SocksProxy.LOCAL_HOST;
  public static final int     ORBOT_PORT    = 9050;

  private final Context application;

  private ProxyType proxyType;

  private String proxySocksHost;
  private int    proxySocksPort;

  private SocksProxy existingProxy;

  private NetworkManager(@NonNull Context context) {
    this.application    = context.getApplicationContext();
    this.proxyType      = ProxyType.NONE;
    this.proxySocksHost = SocksProxy.LOCAL_HOST;
    this.proxySocksPort = ORBOT_PORT;
  }

  @NonNull
  public static NetworkManager create(@NonNull Context context) {
    return new NetworkManager(context);
  }

  public void setNetworkEnabled(boolean enabled) {
    Networking.setEnabled(enabled);
  }

  public boolean isProxyEnabled() {
    return proxyType != ProxyType.NONE;
  }

  public boolean isOrbotAvailable() {
    try {
      application.getPackageManager().getPackageInfo(ORBOT_PACKAGE, 0);
      return true;
    } catch (PackageManager.NameNotFoundException e) {
      return false;
    }
  }

  /** Whether something is accepting SOCKS connections on Orbot's default loopback port. */
  public boolean isOrbotRunning() {
    try (Socket socket = new Socket()) {
      socket.connect(new InetSocketAddress(ORBOT_HOST, ORBOT_PORT), 350);
      return true;
    } catch (IOException e) {
      return false;
    }
  }

  public boolean openOrbot() {
    Intent launchIntent = application.getPackageManager().getLaunchIntentForPackage(ORBOT_PACKAGE);
    if (launchIntent == null) {
      return false;
    }
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    application.startActivity(launchIntent);
    return true;
  }

  @Nullable
  public Intent getOrbotInstallIntent() {
    Intent intent = OrbotHelper.getOrbotInstallIntent(application);
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    return intent;
  }

  public synchronized void setProxyChoice(ProxyType type) {
    proxyType = type;
  }

  public void setProxySocksPort(int port) {
    proxySocksPort = SocksProxy.isValidPort(port) ? port : ORBOT_PORT;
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
    return ORBOT_PORT;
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
    } else if (proxyType == ProxyType.ORBOT) {
      newProxy = new SocksProxy(ORBOT_HOST, ORBOT_PORT);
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
