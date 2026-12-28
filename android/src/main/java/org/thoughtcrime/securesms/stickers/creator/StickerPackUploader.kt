package org.thoughtcrime.securesms.stickers.creator

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.signal.libsignal.net.RequestResult
import org.signal.network.api.CdnApi
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.model.StickerPackId
import org.thoughtcrime.securesms.database.model.StickerPackKey
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.stickers.manage.StickerManagementRepository
import java.util.concurrent.atomic.AtomicInteger

object StickerPackUploader {

  private const val MAX_CONCURRENT_UPLOADS = 3

  suspend fun upload(
    title: String,
    author: String,
    stickers: List<CreatorSticker>,
    coverIndex: Int,
    onProgress: (uploaded: Int, total: Int) -> Unit
  ): UploadedStickerPack = withContext(Dispatchers.IO) {
    val encrypted = StickerPackCrypto.encrypt(title, author, stickers, coverIndex)
    val total = encrypted.encryptedStickers.size

    val forms = when (val result = AppDependencies.stickerApi.getStickerUploadForms(total)) {
      is RequestResult.Success -> result.result
      is RequestResult.RetryableNetworkError -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_network))
      is RequestResult.ApplicationError -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_unknown))
      is RequestResult.NonSuccess -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_invalid))
    }

    if (forms.stickerUploadForms.size < total) {
      throw StickerUploadException(string(R.string.StickerCreator_error_upload_unknown))
    }

    when (val result = AppDependencies.cdnApi.uploadSticker(forms.manifestUploadForm, encrypted.encryptedManifest)) {
      is RequestResult.Success -> Unit
      is RequestResult.NonSuccess -> throw StickerUploadException(mapUploadError(result.error))
      is RequestResult.RetryableNetworkError -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_network))
      is RequestResult.ApplicationError -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_unknown))
    }

    val semaphore = Semaphore(MAX_CONCURRENT_UPLOADS)
    val uploadedCount = AtomicInteger(0)

    coroutineScope {
      encrypted.encryptedStickers.mapIndexed { index, data ->
        async {
          semaphore.withPermit {
            val form = forms.stickerUploadForms[index]
            when (val result = AppDependencies.cdnApi.uploadSticker(form, data)) {
              is RequestResult.Success -> {
                val uploaded = uploadedCount.incrementAndGet()
                onProgress(uploaded, total)
              }
              is RequestResult.NonSuccess -> throw StickerUploadException(mapUploadError(result.error))
              is RequestResult.RetryableNetworkError -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_network))
              is RequestResult.ApplicationError -> throw StickerUploadException(string(R.string.StickerCreator_error_upload_unknown))
            }
          }
        }
      }.awaitAll()
    }

    StickerManagementRepository.installStickerPack(
      packId = StickerPackId(forms.packId),
      packKey = StickerPackKey(encrypted.packKey),
      notify = false
    )

    UploadedStickerPack(
      packId = forms.packId,
      packKey = encrypted.packKey
    )
  }

  private fun mapUploadError(error: CdnApi.UploadError): String {
    return when (error) {
      is CdnApi.UploadError.TooLarge -> string(R.string.StickerCreator_error_upload_too_large)
      is CdnApi.UploadError.RateLimited -> string(R.string.StickerCreator_error_upload_rate_limited)
      is CdnApi.UploadError.InvalidRequest,
      is CdnApi.UploadError.ResumeLocationInvalid,
      is CdnApi.UploadError.ChecksumMismatch -> string(R.string.StickerCreator_error_upload_invalid)
    }
  }

  private fun string(resourceId: Int): String = AppDependencies.application.getString(resourceId)
}
