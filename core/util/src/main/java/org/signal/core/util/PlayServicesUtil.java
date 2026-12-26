package org.signal.core.util;


import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import androidx.annotation.NonNull;

import org.signal.core.util.logging.Log;

public class PlayServicesUtil {

  private static final String TAG = Log.tag(PlayServicesUtil.class);

  public static final String PLAY_SERVICES_PACKAGE = "com.google.android.gms";

  public enum PlayServicesStatus {
    SUCCESS,
    MISSING,
    NEEDS_UPDATE,
    TRANSIENT_ERROR
  }

  /**
   * Google Play Services was removed from this fork, so it is never available. Kept as a
   * constant so existing callers can keep their "is Play Services available?" checks.
   */
  public static PlayServicesStatus getPlayServicesStatus(Context context) {
    Log.i(TAG, "Play Services: removed from this build");
    return PlayServicesStatus.MISSING;
  }

  /** Opens the system app info screen for Play Services, where the user can enable it. */
  public static void openPlayServicesSettings(@NonNull Context context) {
    try {
      context.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", PLAY_SERVICES_PACKAGE, null)));
    } catch (ActivityNotFoundException | SecurityException e) {
      Log.w(TAG, "Unable to open Play Services' app settings", e);
    }
  }
}
