package im.molly.unifiedpush

import im.molly.unifiedpush.model.ConnectionResult
import im.molly.unifiedpush.model.LinkStatus
import im.molly.unifiedpush.model.MollySocketDevice
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import org.signal.core.util.Base64
import org.signal.core.util.Util
import org.signal.core.util.crypto.DeviceNameCipher
import org.signal.core.util.logging.Log
import org.signal.libsignal.net.RequestResult
import org.signal.libsignal.protocol.SessionBuilder
import org.signal.libsignal.protocol.SignalProtocolAddress
import org.signal.libsignal.protocol.util.KeyHelper
import org.signal.network.api.RegistrationApiV2
import org.signal.network.api.RegistrationApiV2.DeviceAttributes
import org.signal.remoteconfig.RemoteConfig
import org.thoughtcrime.securesms.crypto.ReentrantSessionLock
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.dependencies.AppDependencies.keysApi
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.linkdevice.LinkDeviceRepository
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.registration.data.RegistrationRepository
import org.whispersystems.signalservice.api.NetworkResultUtil
import org.whispersystems.signalservice.api.crypto.SignalSessionBuilder
import org.whispersystems.signalservice.api.push.SignalServiceAddress
import org.whispersystems.signalservice.internal.push.DeviceLimit
import org.whispersystems.signalservice.internal.push.DeviceLimitExceededException
import java.io.IOException
import java.net.MalformedURLException

object MollySocketRepository {

  private val TAG = Log.tag(MollySocketRepository::class)

  private val MEDIA_TYPE_JSON = "application/json; charset=utf-8".toMediaType()

  private const val DEVICE_NAME = "MollySocket"

  suspend fun createDevice(): MollySocketDevice {
    Log.d(TAG, "Creating device for MollySocket")

    val password = Util.getSecret(18)
    val deviceId = verifyNewDevice(password)

    return MollySocketDevice(
      deviceId = deviceId,
      password = password,
    )
  }

  private suspend fun verifyNewDevice(password: String): Int {
    val fetchResult = AppDependencies.linkDeviceApi.getDeviceVerificationCode()
    val verificationCode = fetchResult.successOrThrow()

    val registrationId = KeyHelper.generateRegistrationId(false)
    val encryptedDeviceName = DeviceNameCipher.encryptDeviceName(
      DEVICE_NAME.toByteArray(), SignalStore.account.aciIdentityKey
    )

    // Numberless accounts have no PNI, and the service omits both its registration ID and its
    // prekeys for them.
    val pniIdentityKey = SignalStore.account.pniIdentityKeyOrNull

    // The server checks the optionalPhoneNumber capability with numberless accounts
    // https://github.com/signalapp/Signal-Server/blob/398888f224289f2e52baa78e2df285ae179eaad0/service/src/main/java/org/whispersystems/textsecuregcm/controllers/DeviceController.java#L247
    val deviceAttributes = DeviceAttributes(
      fetchesMessages = true,
      registrationId = registrationId,
      pniRegistrationId = pniIdentityKey?.let { RegistrationRepository.getPniRegistrationId() },
      name = Base64.encodeWithPadding(encryptedDeviceName),
      capabilities = RegistrationApiV2.AccountAttributes.Capabilities(
        storage = false,
        versionedExpirationTimer = true,
        attachmentBackfill = true,
        spqr = true,
        usernameChangeSyncMessage = true,
        optionalPhoneNumber = true,
        replyPrivately = true,
        adminRemoveAndDelete = true
      )
    )

    val aciPreKeyCollection = RegistrationRepository.generateSignedAndLastResortPreKeys(SignalStore.account.aciIdentityKey, SignalStore.account.aciPreKeys).let {
      RegistrationApiV2.PreKeyCollection(
        it.identityKey,
        it.signedPreKey,
        it.lastResortKyberPreKey
      )
    }

    val pniPreKeyCollection = pniIdentityKey?.let { pniKey ->
      RegistrationRepository.generateSignedAndLastResortPreKeys(pniKey, SignalStore.account.pniPreKeys).let {
        RegistrationApiV2.PreKeyCollection(
          it.identityKey,
          it.signedPreKey,
          it.lastResortKyberPreKey
        )
      }
    }

    val result = AppDependencies.registrationApiV2.registerAsSecondaryDevice(
      Recipient.self().requireAci(),
      password,
      verificationCode.verificationCode,
      deviceAttributes,
      aciPreKeyCollection,
      pniPreKeyCollection,
      null
    )

    return when (result) {
      is RequestResult.Success -> {
        val deviceId = result.result.deviceId
        SignalStore.account.isMultiDevice = true
        deviceId
      }
      is RequestResult.NonSuccess<RegistrationApiV2.RegisterAsLinkedDeviceError> -> {
        if (result.error is RegistrationApiV2.RegisterAsLinkedDeviceError.MaxLinkedDevices) {
          // The mapped 411 error doesn't carry the server's current/max, so use the configured limit.
          // +1 to match the server's count, which includes the primary device.
          throw DeviceLimitExceededException(DeviceLimit(max = RemoteConfig.maxLinkedDevices + 1))
        } else {
          throw IOException("NonSuccess linked device response: ${result.error}")
        }
      }
      is RequestResult.RetryableNetworkError -> throw result.networkError
      is RequestResult.ApplicationError -> throw result.cause
    }
  }

  /**
   * We need to load prekeys, else we get a bug if MollySocket is the only linked device:
   * - SignalStore.account.isMultiDevice is set to `true` => we try to [sendSyncMessage][org.whispersystems.signalservice.api.SignalServiceMessageSender.sendSyncMessage]
   * - [SignalServiceAccountDataStore.containsSession] returns false for this device
   * - So, [getEncryptedMessage][org.whispersystems.signalservice.api.SignalServiceMessageSender.getEncryptedMessage] removes this device => it returns a OutgoingPushMessageList with an empty message list
   * - [sendMessage][org.whispersystems.signalservice.api.SignalServiceMessageSender.sendMessage] fails with NonSuccessfulResponseCodeException: [400],
   *     we don't get the Mismatched device exception [409] which allow handling ExtraDevices/MissingDevices.
   * - We're stuck in a loop where we can't send a message.
   */
  fun loadPreKeysForDevice(deviceId: Int) {
    val recipient = SignalServiceAddress(Recipient.self().requireAci())
    val localProtocolAddress = SignalProtocolAddress(recipient.identifier, deviceId)
    val aciStore = AppDependencies.protocolStore.aci()
    val preKeys = NetworkResultUtil.toPreKeysLegacy(
      keysApi.getPreKeysSync(
        destination = recipient, sealedSenderAccess = null, deviceId = deviceId
      )
    )
    preKeys.forEach { preKey ->
      val preKeyAddress = SignalProtocolAddress(recipient.identifier, preKey.deviceId)
      val sessionBuilder = SignalSessionBuilder(
        ReentrantSessionLock.INSTANCE,
        SessionBuilder(aciStore, preKeyAddress, localProtocolAddress)
      )
      sessionBuilder.process(preKey)
    }
  }

  fun removeDevice(device: MollySocketDevice): Boolean {
    return runBlocking {
      LinkDeviceRepository.removeDevice(device.deviceId)
    }
  }

  /**
   * Removes leftover linked devices created by MollySocket for this account, for example after an
   * interrupted device creation or an older app version that did not persist the device before
   * loading its pre-keys. This frees linked-device slots so registration can recover.
   */
  fun removeStaleMollySocketDevices(keepDeviceId: Int? = SignalStore.unifiedpush.device?.deviceId): Int {
    val devices = try {
      runBlocking { LinkDeviceRepository.loadDevices() }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to load linked devices while cleaning up MollySocket devices", e)
      null
    } ?: return 0

    var removed = 0
    devices.forEach { device ->
      if (device.id != SignalServiceAddress.DEFAULT_DEVICE_ID && device.id != keepDeviceId && device.name == DEVICE_NAME) {
        val success = try {
          runBlocking { LinkDeviceRepository.removeDevice(device.id) }
        } catch (e: Exception) {
          Log.w(TAG, "Failed to remove stale MollySocket device ${device.id}", e)
          false
        }
        if (success) {
          removed++
          Log.i(TAG, "Removed stale MollySocket device ${device.id}")
        }
      }
    }
    return removed
  }

  fun getDeviceStatus(device: MollySocketDevice): LinkStatus {
    return when (device.isLinked()) {
      true -> LinkStatus.LINKED
      false -> LinkStatus.NOT_LINKED
      else -> LinkStatus.UNKNOWN
    }
  }

  private fun MollySocketDevice.isLinked(): Boolean? {
    return runBlocking {
      LinkDeviceRepository.loadDevices()?.any {
        it.id == deviceId && it.name == DEVICE_NAME
      }
    }
  }

  fun discoverMollySocketServer(url: HttpUrl): Boolean {
    try {
      val request = Request.Builder().url(url).build()
      val client = AppDependencies.okHttpClient.newBuilder().build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          Log.w(TAG, "Unexpected code: ${response.code}")
          return false
        }
        val body = response.body?.string() ?: return false
        val mollySocket = JSONObject(body).optJSONObject("mollysocket") ?: return false
        if (mollySocket.optString("version").isEmpty()) {
          Log.w(TAG, "MollySocket response did not contain a version: $body")
          return false
        }
      }
      Log.d(TAG, "URL is OK")
    } catch (e: JSONException) {
      Log.w(TAG, "Invalid MollySocket JSON response", e)
      return false
    } catch (e: MalformedURLException) {
      Log.w(TAG, "Malformed MollySocket URL: $url", e)
      return false
    } catch (e: Exception) {
      Log.w(TAG, "Exception during MollySocket discovery", e)
      throw IOException("Can not check server status", e)
    }
    return true
  }

  @Throws(IOException::class)
  fun registerDeviceOnServer(
    url: HttpUrl,
    device: MollySocketDevice,
    endpoint: String,
    ping: Boolean = false,
  ): ConnectionResult? {
    val postBody = JSONObject().apply {
      put("uuid", SignalStore.account.requireAci().toString())
      put("device_id", device.deviceId)
      put("password", device.password)
      put("endpoint", endpoint)
      put("ping", ping)
    }.toString().toRequestBody(MEDIA_TYPE_JSON)

    val request = Request.Builder().url(url).post(postBody).build()
    val client = AppDependencies.okHttpClient.newBuilder().build()

    client.newCall(request).execute().use { response ->
      val bodyText = response.body?.string()
      if (!response.isSuccessful) {
        val detail = bodyText?.trim()?.take(200)
        Log.w(TAG, "MollySocket registration failed: HTTP ${response.code} body=$detail")
        SignalStore.unifiedpush.lastError = if (detail.isNullOrEmpty()) {
          "MollySocket server returned HTTP ${response.code}"
        } else {
          "MollySocket server returned HTTP ${response.code}: $detail"
        }
        return null
      }

      val status = try {
        JSONObject(bodyText ?: throw JSONException("Empty response body"))
          .optJSONObject("mollysocket")
          ?.optString("status")
      } catch (e: JSONException) {
        Log.w(TAG, "Invalid MollySocket registration response: ${bodyText?.take(200)}", e)
        SignalStore.unifiedpush.lastError = "Invalid MollySocket response: ${bodyText?.trim()?.take(200) ?: "empty body"}"
        return null
      }

      val result = ConnectionResult.entries.firstOrNull { it.toString() == status }
      Log.d(TAG, "Status: $status")
      if (result == null) {
        SignalStore.unifiedpush.lastError = "MollySocket returned unknown status: ${status?.ifEmpty { null } ?: "missing"}"
      } else if (result == ConnectionResult.INTERNAL_ERROR) {
        SignalStore.unifiedpush.lastError = "MollySocket server reported an internal error"
      }
      return result
    }
  }
}
