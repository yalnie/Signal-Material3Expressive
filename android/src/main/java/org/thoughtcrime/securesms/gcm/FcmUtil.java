package org.thoughtcrime.securesms.gcm;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.WorkerThread;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.installations.FirebaseInstallations;
import com.google.firebase.installations.FirebaseInstallationsException;
import com.google.firebase.messaging.FirebaseMessaging;

import org.signal.core.util.logging.Log;
import org.thoughtcrime.securesms.R;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

public final class FcmUtil {

  private static final String TAG = Log.tag(FcmUtil.class);

  /**
   * Retrieves the current FCM token. If one isn't available, it'll be generated.
   */
  @WorkerThread
  public static Optional<String> getToken(Context context) {
    if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS) {
      return getTokenWithoutAvailCheck(context);
    }
    return Optional.empty();
  }

  @WorkerThread
  public static Optional<String> getTokenWithoutAvailCheck(Context context) {
    String token = null;

    try {
      FirebaseApp app = FirebaseApp.initializeApp(context);
      if (app == null) {
        app = FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
            .setApplicationId(context.getString(R.string.google_app_id))
            .setGcmSenderId(context.getString(R.string.gcm_defaultSenderId))
            .setApiKey(context.getString(R.string.google_api_key))
            .setProjectId(context.getString(R.string.project_id))
            .build());
      }
      if (app == null) {
        Log.w(TAG, "Unable to initialize Firebase.");
        return Optional.empty();
      }

      token = Tasks.await(FirebaseMessaging.getInstance(app).getToken());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      Log.w(TAG, "Was interrupted while waiting for the token.");
    } catch (ExecutionException e) {
      Log.w(TAG, "Failed to get the token.", e.getCause());
    } catch (Throwable t) {
      Log.w(TAG, "Failed to get the token.", t);
    }

    return Optional.ofNullable(TextUtils.isEmpty(token) ? null : token);
  }

  @WorkerThread
  public static void deleteFirebaseInstallationId(Context context) throws IOException {
    FirebaseApp firebaseApp = FirebaseApp.initializeApp(context);

    if (firebaseApp != null) {
      try {
        Tasks.await(FirebaseInstallations.getInstance(firebaseApp).delete());
      } catch (InterruptedException e) {
        Log.w(TAG, "FID deletion interrupted");
      } catch (ExecutionException e) {
        Throwable cause = e.getCause();
        Log.w(TAG, "Failed to delete FID", cause);
        if (cause instanceof FirebaseInstallationsException) {
          throw new IOException(cause);
        }
      }
    }
  }
}
