package im.molly.unifiedpush.components.settings.app.notifications

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import im.molly.unifiedpush.UnifiedPushDistributor
import im.molly.unifiedpush.model.MollySocket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.signal.core.util.Util
import org.thoughtcrime.securesms.ApplicationContext
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.jobs.UnifiedPushRefreshJob
import org.thoughtcrime.securesms.keyvalue.SettingsValues
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.keyvalue.UnifiedPushValues
import org.unifiedpush.android.connector.UnifiedPush

class UnifiedPushSettingsViewModel(private val application: Application) : ViewModel() {

  private val _state = MutableStateFlow(getState())
  val state: StateFlow<UnifiedPushSettingsState> = _state.asStateFlow()

  fun refresh() {
    _state.value = getState()
  }

  fun updateRegistration(pingOnRegister: Boolean = false) {
    AppDependencies.jobManager.add(UnifiedPushRefreshJob(pingOnRegister))
  }

  private fun getState(): UnifiedPushSettingsState {
    val nDistributors = UnifiedPush.getDistributors(application).size
    val saved = UnifiedPush.getSavedDistributor(application)
    val ack = saved != null && UnifiedPush.getAckDistributor(application) == saved

    val selected = saved?.let { appId ->
      val name = try {
        val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          application.packageManager.getApplicationInfo(
            appId, PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
          )
        } else {
          application.packageManager.getApplicationInfo(appId, 0)
        }
        application.packageManager.getApplicationLabel(ai)
      } catch (e: PackageManager.NameNotFoundException) {
        appId
      } as String

      Distributor(
        applicationId = appId,
        name = name
      )
    }

    return UnifiedPushSettingsState(
      airGapped = SignalStore.unifiedpush.airGapped,
      device = SignalStore.unifiedpush.device,
      aci = SignalStore.account.aci?.toString(),
      registrationStatus = SignalStore.unifiedpush.registrationStatus,
      nDistributors = nDistributors,
      selected = selected,
      selectedNotAck = !ack,
      endpoint = SignalStore.unifiedpush.endpoint,
      mollySocketUrl = SignalStore.unifiedpush.mollySocketUrl,
      lastError = SignalStore.unifiedpush.lastError,
    )
  }

  fun setMollySocket(mollySocket: MollySocket) {
    SignalStore.unifiedpush.updateMollySocket(mollySocket)
    SignalStore.unifiedpush.lastError = null

    SignalStore.settings.preferredNotificationMethod = SettingsValues.NotificationDeliveryMethod.UNIFIEDPUSH
    ApplicationContext.getInstance(application).updatePushNotificationServices()
    AppDependencies.resetNetwork()
    AppDependencies.startNetwork()

    UnifiedPushDistributor.registerApp(SignalStore.unifiedpush.vapidPublicKey)
    refresh()
    updateRegistration()
  }

  fun selectFirstDistributor() {
    UnifiedPushDistributor.selectFirstDistributor()
    UnifiedPushDistributor.registerApp(SignalStore.unifiedpush.vapidPublicKey)
    refresh()
    updateRegistration()
  }

  fun pingMollySocket() {
    refresh()
    updateRegistration(pingOnRegister = true)
  }

  fun copyParamsToClipboard(context: Context) {
    val parameters = state.value.serverParameters ?: ""
    Util.writeTextToClipboard(context, "Server parameters", parameters)
  }

  fun copyAciToClipboard(context: Context) {
    val aci = state.value.aci ?: ""
    Util.writeTextToClipboard(context, "Account ID", aci)
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return requireNotNull(modelClass.cast(UnifiedPushSettingsViewModel(application)))
    }
  }
}

fun UnifiedPushValues.updateMollySocket(mollySocket: MollySocket) {
  airGapped = mollySocket is MollySocket.AirGapped
  mollySocketUrl = (mollySocket as? MollySocket.WebServer)?.url

  val changed = vapidPublicKey != mollySocket.vapid
  vapidPublicKey = mollySocket.vapid

  if (changed) {
    vapidKeySynced = false
    endpoint = null
  }

  lastReceivedTime = 0
}
