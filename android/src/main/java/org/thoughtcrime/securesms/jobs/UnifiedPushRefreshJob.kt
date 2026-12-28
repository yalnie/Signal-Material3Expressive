package org.thoughtcrime.securesms.jobs

import im.molly.unifiedpush.MollySocketRepository
import im.molly.unifiedpush.UnifiedPushDistributor
import im.molly.unifiedpush.UnifiedPushNotificationBuilder
import im.molly.unifiedpush.model.LinkStatus
import im.molly.unifiedpush.model.MollySocketDevice
import im.molly.unifiedpush.model.RegistrationStatus
import im.molly.unifiedpush.model.toRegistrationStatus
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.signal.core.util.eventbus.EventBus
import org.signal.core.util.logging.Log
import org.signal.network.exceptions.NonSuccessfulResponseCodeException
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.events.PushServiceEvent
import org.thoughtcrime.securesms.jobmanager.Job
import org.thoughtcrime.securesms.jobmanager.JsonJobData
import org.thoughtcrime.securesms.jobmanager.impl.NetworkConstraint
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.messages.IncomingMessageObserver
import org.whispersystems.signalservice.internal.push.DeviceLimitExceededException
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Handles UnifiedPush registration and ensures the MollySocket status is up-to-date.
 * Unregisters if the account is not registered or UnifiedPush is disabled.
 *
 * @param testPing Send a ping notification with the registration.
 *   Used during first registration to a new MollySocket server.
 * @param fromNewEndpoint Avoid registration cycle: if the Job is run from
 *   the receiver "onNewEndpoint", it will not register to the distributor.
 */
class UnifiedPushRefreshJob private constructor(
  private val testPing: Boolean,
  private val fromNewEndpoint: Boolean,
  parameters: Parameters,
) : BaseJob(parameters) {

  constructor() : this(testPing = false)

  constructor(testPing: Boolean) : this(testPing = testPing, fromNewEndpoint = false)

  constructor(testPing: Boolean, fromNewEndpoint: Boolean) : this(
    testPing = testPing,
    fromNewEndpoint = fromNewEndpoint,
    parameters = Parameters.Builder()
      .setQueue(KEY)
      .addConstraint(NetworkConstraint.KEY)
      .setMaxAttempts(3)
      .setLifespan(TimeUnit.HOURS.toMillis(6))
      .build()
  )

  @Throws(Exception::class)
  public override fun onRun() {
    val hasAccount = SignalStore.account.isRegistered
    val enabled = SignalStore.unifiedpush.enabled
    val currentStatus = SignalStore.unifiedpush.registrationStatus

    Log.d(TAG, "Current registration status: $currentStatus")

    if (!hasAccount) {
      Log.w(TAG, "User is not registered. Skipping.")
      return
    }

    if (!enabled) {
      Log.d(TAG, "UnifiedPush is disabled.")
      cleanupMollySocketDevice()
      return
    }

    try {
      validateMollySocketDevice()

      val newStatus = runBlocking { checkRegistrationStatus() }
      if (currentStatus == newStatus) {
        Log.d(TAG, "Registration status unchanged.")
      } else {
        Log.d(TAG, "Updated registration status: $newStatus")
        SignalStore.unifiedpush.registrationStatus = newStatus

        if ((currentStatus == RegistrationStatus.REGISTERED) != (newStatus == RegistrationStatus.REGISTERED)) {
          AppDependencies.jobManager.add(RefreshAttributesJob())
        }
      }

      when (newStatus) {
        RegistrationStatus.REGISTERED -> {
          SignalStore.unifiedpush.lastError = null
          UnifiedPushNotificationBuilder(context).clearAlerts()
        }
        RegistrationStatus.FORBIDDEN_ENDPOINT -> UnifiedPushNotificationBuilder(context).setNotificationMollySocketForbiddenEndpoint()
        RegistrationStatus.FORBIDDEN_UUID -> UnifiedPushNotificationBuilder(context).setNotificationMollySocketForbiddenUuid()
        RegistrationStatus.FORBIDDEN_PASSWORD -> UnifiedPushNotificationBuilder(context).setNotificationMollySocketForbiddenPassword()
        else -> {}
      }
    } catch (t: Throwable) {
      Log.e(TAG, "Error checking registration status", t)
      SignalStore.unifiedpush.lastError = "${t.javaClass.simpleName}: ${t.message ?: "Unknown error"}"

      if (currentStatus != RegistrationStatus.REGISTERED) {
        SignalStore.unifiedpush.registrationStatus = RegistrationStatus.UNKNOWN
      }

      // Re-throw the exception as IOException for retry
      when (t) {
        is IOException -> throw t
        else -> throw IOException(t)
      }
    } finally {
      AppDependencies.resetNetwork()
      AppDependencies.startNetwork()
      if (SignalStore.account.pushAvailable) {
        IncomingMessageObserver.stopForegroundService(context)
      }
      EventBus.default.post(PushServiceEvent)
    }
  }

  private suspend fun checkRegistrationStatus(): RegistrationStatus {
    val endpoint = SignalStore.unifiedpush.endpoint
    val airGapped = SignalStore.unifiedpush.airGapped
    val mollySocketUrl = SignalStore.unifiedpush.mollySocketUrl?.toHttpUrlOrNull()
    val lastReceivedTime = SignalStore.unifiedpush.lastReceivedTime
    val vapid = SignalStore.unifiedpush.vapidPublicKey

    Log.d(TAG, "Last notification received at: $lastReceivedTime")

    if (vapid == null) {
      Log.e(TAG, "Missing VAPID public key.")
      return RegistrationStatus.PENDING
    }

    if (!fromNewEndpoint) {
      UnifiedPushDistributor.registerApp(vapid)
    }

    if (!UnifiedPushDistributor.checkIfActive() || endpoint == null) {
      Log.e(TAG, "Distributor is not active or endpoint is missing.")
      return RegistrationStatus.PENDING
    }

    if (!airGapped && mollySocketUrl == null) {
      Log.e(TAG, "Missing MollySocket URL.")
      return RegistrationStatus.PENDING
    }

    val device = SignalStore.unifiedpush.device ?: createDeviceOrNull() ?: return RegistrationStatus.PENDING

    // Keep the linked MollySocket device persisted before touching pre-keys so a transient
    // pre-key failure cannot cause us to burn another linked-device slot on every retry.
    if (!SignalStore.unifiedpush.preKeysLoaded) {
      try {
        runBlocking { MollySocketRepository.loadPreKeysForDevice(device.deviceId) }
        SignalStore.unifiedpush.preKeysLoaded = true
      } catch (e: Exception) {
        Log.w(TAG, "Failed to load pre-keys for MollySocket device $device", e)
        throw IOException(e)
      }
    }

    if (airGapped) {
      return if (lastReceivedTime > 0) {
        Log.d(TAG, "Air-gapped server: Device is registered.")
        RegistrationStatus.REGISTERED
      } else {
        Log.d(TAG, "Air gapped server: Manual registration required!")
        RegistrationStatus.PENDING
      }
    }

    Log.d(TAG, "Re-registering $device on MollySocket server...")

    val result = MollySocketRepository.registerDeviceOnServer(
      url = mollySocketUrl!!,
      device = device,
      endpoint = endpoint,
      ping = testPing,
    )

    Log.d(TAG, "Registration result: $result")

    return result.toRegistrationStatus()
  }

  private suspend fun createDeviceOrNull(): MollySocketDevice? {
    try {
      return createAndStoreDevice()
    } catch (e: DeviceLimitExceededException) {
      Log.w(TAG, "Device limit exceeded: max ${e.max} devices. Trying to free stale MollySocket devices.")
      val removed = MollySocketRepository.removeStaleMollySocketDevices(keepDeviceId = null)
      if (removed > 0) {
        Log.i(TAG, "Removed $removed stale MollySocket device(s), retrying device creation.")
        try {
          return createAndStoreDevice()
        } catch (e2: DeviceLimitExceededException) {
          reportDeviceLimitExceeded(e2)
          return null
        } catch (e2: IOException) {
          throw e2
        } catch (e2: Exception) {
          SignalStore.unifiedpush.lastError = e2.message ?: e2.javaClass.simpleName
          throw IOException(e2)
        }
      }
      reportDeviceLimitExceeded(e)
      return null
    } catch (e: IOException) {
      throw e
    } catch (e: Exception) {
      SignalStore.unifiedpush.lastError = e.message ?: e.javaClass.simpleName
      throw IOException(e)
    }
  }

  private suspend fun createAndStoreDevice(): MollySocketDevice {
    return MollySocketRepository.createDevice().also { newDevice ->
      SignalStore.unifiedpush.device = newDevice
      SignalStore.unifiedpush.vapidKeySynced = true
      SignalStore.unifiedpush.preKeysLoaded = false
      Log.d(TAG, "Created new MollySocket device: $newDevice")
    }
  }

  private fun reportDeviceLimitExceeded(e: DeviceLimitExceededException) {
    Log.e(TAG, "Device limit exceeded: max ${e.max} devices.")
    SignalStore.unifiedpush.lastError = "Linked device limit reached (max ${e.max - 1})"
    UnifiedPushNotificationBuilder(context).setNotificationDeviceLimitExceeded(e.max)
  }

  @Throws(IOException::class)
  private fun validateMollySocketDevice() {
    val device = SignalStore.unifiedpush.device ?: return
    val vapidSynced = SignalStore.unifiedpush.vapidKeySynced

    when (MollySocketRepository.getDeviceStatus(device)) {
      LinkStatus.LINKED -> {
        if (!vapidSynced) {
          Log.w(TAG, "VAPID key mismatch, will remove previous linked $device.")
          removeAndClearDevice(device)
        }
      }

      LinkStatus.NOT_LINKED -> {
        Log.w(TAG, "$device no longer linked, will be recreated.")
        clearDevice()
      }

      LinkStatus.UNKNOWN -> {
        if (!vapidSynced) {
          throw IOException("VAPID key mismatch, but cannot determine $device link status.")
        }
        return // Optimistically assume the device is linked
      }
    }
  }

  @Throws(IOException::class)
  private fun cleanupMollySocketDevice() {
    if (SignalStore.unifiedpush.airGapped) {
      Log.d(TAG, "MollySocket is air-gapped, cleanup skipped.")
      return
    }

    val device = SignalStore.unifiedpush.device ?: return
    Log.d(TAG, "Cleaning up non-air-gapped $device...")

    when (MollySocketRepository.getDeviceStatus(device)) {
      LinkStatus.LINKED -> removeAndClearDevice(device)
      LinkStatus.NOT_LINKED -> clearDevice()
      LinkStatus.UNKNOWN -> {
        throw IOException("Cannot determine $device link status during cleanup.")
      }
    }
  }

  @Throws(IOException::class)
  private fun removeAndClearDevice(device: MollySocketDevice) {
    if (!MollySocketRepository.removeDevice(device)) {
      throw IOException("Failed to remove MollySocket. Will retry.")
    }
    clearDevice()
  }

  private fun clearDevice() {
    SignalStore.unifiedpush.device = null
    SignalStore.unifiedpush.preKeysLoaded = false
  }

  override fun onFailure() = Unit

  public override fun onShouldRetry(throwable: Exception): Boolean {
    return throwable !is NonSuccessfulResponseCodeException
  }

  override fun serialize(): ByteArray? {
    return JsonJobData.Builder()
      .putBoolean(KEY_PING, testPing)
      .putBoolean(KEY_FROM_NEW_ENDPOINT, fromNewEndpoint)
      .serialize()
  }

  override fun getFactoryKey(): String = KEY

  class Factory : Job.Factory<UnifiedPushRefreshJob?> {
    override fun create(parameters: Parameters, serializedData: ByteArray?): UnifiedPushRefreshJob {
      val data = JsonJobData.deserialize(serializedData)
      return UnifiedPushRefreshJob(
        testPing = data.getBoolean(KEY_PING),
        fromNewEndpoint = data.getBoolean(KEY_FROM_NEW_ENDPOINT),
        parameters = parameters,
      )
    }
  }

  companion object {
    private val TAG = Log.tag(UnifiedPushRefreshJob::class.java)

    const val KEY = "UnifiedPushRefreshJob"
    private const val KEY_PING = "ping"
    private const val KEY_FROM_NEW_ENDPOINT = "fromNewEndpoint"
  }
}
