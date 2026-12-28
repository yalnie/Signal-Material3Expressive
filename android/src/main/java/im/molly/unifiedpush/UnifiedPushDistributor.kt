package im.molly.unifiedpush

import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.unifiedpush.android.connector.UnifiedPush

object UnifiedPushDistributor {

  @JvmStatic
  fun registerApp(vapid: String?) {
    val context = AppDependencies.application
    if (UnifiedPush.getSavedDistributor(context) == null) {
      selectFirstDistributor()
    }
    UnifiedPush.register(context, vapid = vapid)
  }

  @JvmStatic
  fun unregisterApp() {
    UnifiedPush.unregister(AppDependencies.application)
    // MessagingReceiver.onUnregistered won't be called after the unregistration request
    SignalStore.unifiedpush.endpoint = null
  }

  fun selectFirstDistributor() {
    val context = AppDependencies.application
    if (UnifiedPush.getAckDistributor(context) != null) {
      return
    }
    UnifiedPush.getDistributors(context).firstOrNull { it != context.packageName }?.also {
      UnifiedPush.saveDistributor(context, it)
    }
  }

  fun hasDistributor(): Boolean {
    return UnifiedPush.getDistributors(AppDependencies.application).isNotEmpty()
  }

  fun checkIfActive(): Boolean {
    return UnifiedPush.getAckDistributor(AppDependencies.application) != null
  }
}
