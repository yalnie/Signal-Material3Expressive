package org.thoughtcrime.securesms.stickers.creator

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.stickers.telegram.TelegramStickerImporter
import org.thoughtcrime.securesms.stickers.telegram.TelegramStickerLink

class StickerCreatorViewModel : ViewModel() {

  companion object {
    const val MAX_STICKERS = 200
    const val MAX_PICK_BATCH = 100
    private const val MAX_META_LENGTH = 100
  }

  private val app = AppDependencies.application

  private val _state = MutableStateFlow(StickerCreatorState())
  val state: StateFlow<StickerCreatorState> = _state.asStateFlow()

  private var processingJob: Job? = null
  private var uploadJob: Job? = null
  private var importJob: Job? = null
  private var importUrl: String? = null

  fun onImagesSelected(uris: List<Uri>) {
    if (uris.isEmpty() || processingJob?.isActive == true) {
      return
    }

    val remaining = MAX_STICKERS - _state.value.stickers.size
    if (remaining <= 0) {
      showSnackbar(app.getString(R.string.StickerCreator_error_max_stickers, MAX_STICKERS))
      return
    }

    val selected = uris.take(remaining)
    if (uris.size > remaining) {
      showSnackbar(app.getString(R.string.StickerCreator_error_max_stickers, MAX_STICKERS))
    }

    val preferFps = _state.value.preferFps

    processingJob = viewModelScope.launch {
      _state.update { it.copy(processing = ProcessingState(completed = 0, total = selected.size)) }

      val added = mutableListOf<CreatorSticker>()
      val failures = mutableListOf<StickerProcessingException>()

      selected.forEachIndexed { index, uri ->
        try {
          added += StickerImageProcessor.process(app, uri, preferFps)
        } catch (e: CancellationException) {
          throw e
        } catch (e: StickerProcessingException) {
          failures += e
        } catch (e: Exception) {
          failures += StickerProcessingException.Unreadable
        }

        _state.update { current ->
          current.copy(processing = ProcessingState(completed = index + 1, total = selected.size))
        }
      }

      _state.update { current ->
        val stickers = current.stickers + added
        val coverId = current.coverId ?: stickers.firstOrNull()?.id
        val message = when {
          failures.isEmpty() -> current.snackbar
          selected.size == 1 -> failures.first().userMessage()
          else -> app.getString(R.string.StickerCreator_error_some_images, failures.size, selected.size)
        }
        current.copy(
          stickers = stickers,
          coverId = coverId,
          processing = null,
          snackbar = message
        )
      }
    }
  }

  fun removeSticker(id: String) {
    _state.update { current ->
      val stickers = current.stickers.filterNot { it.id == id }
      val coverId = if (current.coverId == id) stickers.firstOrNull()?.id else current.coverId
      current.copy(stickers = stickers, coverId = coverId)
    }
  }

  fun setCover(id: String) {
    _state.update { current ->
      if (current.stickers.any { it.id == id }) current.copy(coverId = id) else current
    }
  }

  fun onEmojiClicked(id: String) {
    _state.update { it.copy(emojiPickerStickerId = id) }
  }

  fun onEmojiPickerDismissed() {
    _state.update { it.copy(emojiPickerStickerId = null) }
  }

  fun onEmojiSelected(emoji: String) {
    val stickerId = _state.value.emojiPickerStickerId ?: return
    _state.update { current ->
      current.copy(
        stickers = current.stickers.map { sticker ->
          if (sticker.id == stickerId) sticker.copy(emoji = emoji) else sticker
        },
        emojiPickerStickerId = null
      )
    }
  }

  fun setTitle(value: String) {
    _state.update { it.copy(title = value.take(MAX_META_LENGTH)) }
  }

  fun setAuthor(value: String) {
    _state.update { it.copy(author = value.take(MAX_META_LENGTH)) }
  }

  fun setPreferFps(enabled: Boolean) {
    _state.update { it.copy(preferFps = enabled) }
  }

  fun onNextFromStickers() {
    val current = _state.value
    when {
      current.processing != null -> return
      current.stickers.any { it.emoji.isNullOrBlank() } -> showSnackbar(app.getString(R.string.StickerCreator_error_emoji_needed))
      current.stickers.isNotEmpty() -> _state.update { it.copy(step = StickerCreatorStep.Details, snackbar = null) }
    }
  }

  fun onNextFromDetails() {
    val current = _state.value
    if (current.title.isBlank() || current.author.isBlank()) {
      showSnackbar(app.getString(R.string.StickerCreator_error_title_author))
      return
    }
    _state.update { it.copy(dialog = StickerCreatorDialog.ConfirmCreate, snackbar = null) }
  }

  fun startTelegramImport(url: String) {
    if (importJob?.isActive == true) {
      return
    }
    importUrl = url
    launchImport(url)
  }

  fun retryTelegramImport() {
    val url = importUrl ?: return
    if (importJob?.isActive == true) {
      return
    }
    launchImport(url)
  }

  fun onCancelImport() {
    importJob?.cancel()
    importJob = null
    importUrl = null
    _state.update {
      it.copy(
        importState = null,
        step = StickerCreatorStep.Stickers,
        finishRequested = true
      )
    }
  }

  private fun launchImport(url: String) {
    _state.update {
      it.copy(
        step = StickerCreatorStep.Importing,
        importState = StickerImportState.InProgress(StickerImportProgress(StickerImportPhase.LoadingPack)),
        snackbar = null,
        dialog = StickerCreatorDialog.None
      )
    }

    importJob = viewModelScope.launch {
      try {
        val link = TelegramStickerLink.parse(Uri.parse(url))
          ?: throw StickerImportException(StickerImportError.InvalidLink)

        val imported = TelegramStickerImporter.importPack(app, link, _state.value.preferFps) { progress ->
          _state.update { current ->
            if (current.step == StickerCreatorStep.Importing) {
              current.copy(importState = StickerImportState.InProgress(progress))
            } else {
              current
            }
          }
        }

        val stickers = imported.stickers
        val snackbar = if (stickers.size < imported.totalCount) {
          app.getString(R.string.StickerCreator_import_partial, stickers.size, imported.totalCount)
        } else {
          app.getString(R.string.StickerCreator_import_complete, stickers.size)
        }

        _state.update { current ->
          current.copy(
            step = StickerCreatorStep.Details,
            stickers = stickers,
            coverId = stickers.firstOrNull()?.id,
            title = imported.title.take(MAX_META_LENGTH),
            author = app.getString(R.string.StickerCreator_import_author).take(MAX_META_LENGTH),
            importState = null,
            snackbar = snackbar
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: StickerImportException) {
        _state.update {
          it.copy(
            step = StickerCreatorStep.Importing,
            importState = StickerImportState.Failed(e.error)
          )
        }
      } catch (e: Exception) {
        _state.update {
          it.copy(
            step = StickerCreatorStep.Importing,
            importState = StickerImportState.Failed(StickerImportError.InvalidResponse)
          )
        }
      }
    }
  }

  fun onConfirmCreate() {
    _state.update { it.copy(dialog = StickerCreatorDialog.None) }
    startUpload()
  }

  fun onCancelUpload() {
    cancelUpload()
  }

  fun onDialogDismissed() {
    _state.update { it.copy(dialog = StickerCreatorDialog.None) }
  }

  fun onConfirmDiscard() {
    _state.update { it.copy(dialog = StickerCreatorDialog.None, finishRequested = true) }
  }

  fun onLinkCopied() {
    _state.update { it.copy(snackbar = app.getString(R.string.StickerCreator_link_copied)) }
  }

  fun onSnackbarDismissed() {
    _state.update { it.copy(snackbar = null) }
  }

  fun onBackPressed() {
    val current = _state.value
    when (current.step) {
      StickerCreatorStep.Stickers -> {
        if (current.stickers.isEmpty() && current.title.isBlank() && current.author.isBlank()) {
          _state.update { it.copy(finishRequested = true) }
        } else {
          _state.update { it.copy(dialog = StickerCreatorDialog.ConfirmDiscard) }
        }
      }
      StickerCreatorStep.Details -> _state.update { it.copy(step = StickerCreatorStep.Stickers) }
      StickerCreatorStep.Uploading -> cancelUpload()
      StickerCreatorStep.Importing -> onCancelImport()
      StickerCreatorStep.Share -> _state.update { it.copy(finishRequested = true) }
    }
  }

  private fun startUpload() {
    val current = _state.value
    val coverIndex = current.stickers.indexOfFirst { it.id == current.coverId }.coerceAtLeast(0)

    uploadJob = viewModelScope.launch {
      _state.update { it.copy(step = StickerCreatorStep.Uploading, uploadProgress = null) }

      try {
        val pack = StickerPackUploader.upload(
          title = current.title.trim(),
          author = current.author.trim(),
          stickers = current.stickers,
          coverIndex = coverIndex,
          onProgress = { uploaded, total ->
            _state.update { it.copy(uploadProgress = UploadProgress(uploaded = uploaded, total = total)) }
          }
        )
        _state.update {
          it.copy(
            step = StickerCreatorStep.Share,
            uploadedPack = pack,
            uploadProgress = null
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val message = e.message ?: app.getString(R.string.StickerCreator_error_upload_unknown)
        _state.update {
          it.copy(
            step = StickerCreatorStep.Details,
            uploadProgress = null,
            dialog = StickerCreatorDialog.Error(message)
          )
        }
      }
    }
  }

  private fun cancelUpload() {
    uploadJob?.cancel()
    uploadJob = null
    _state.update { it.copy(step = StickerCreatorStep.Details, uploadProgress = null) }
  }

  private fun showSnackbar(message: String) {
    _state.update { it.copy(snackbar = message) }
  }

  private fun StickerProcessingException.userMessage(): String {
    return when (this) {
      StickerProcessingException.TooLarge -> app.getString(R.string.StickerCreator_error_too_large)
      StickerProcessingException.AnimatedNotSquare -> app.getString(R.string.StickerCreator_error_apng_not_square)
      StickerProcessingException.AnimatedDimensions -> app.getString(R.string.StickerCreator_error_apng_dimensions)
      StickerProcessingException.AnimatedMustLoop -> app.getString(R.string.StickerCreator_error_apng_must_loop)
      StickerProcessingException.AnimationDecodeFailed -> app.getString(R.string.StickerCreator_error_animation_decode)
      StickerProcessingException.AnimationEncodingFailed -> app.getString(R.string.StickerCreator_error_animation_encode)
      StickerProcessingException.Unreadable -> app.getString(R.string.StickerCreator_error_unreadable)
    }
  }
}

sealed interface StickerCreatorStep {
  data object Stickers : StickerCreatorStep
  data object Details : StickerCreatorStep
  data object Uploading : StickerCreatorStep
  data object Importing : StickerCreatorStep
  data object Share : StickerCreatorStep
}

sealed interface StickerCreatorDialog {
  data object None : StickerCreatorDialog
  data object ConfirmCreate : StickerCreatorDialog
  data object ConfirmDiscard : StickerCreatorDialog
  data class Error(val message: String) : StickerCreatorDialog
}

data class ProcessingState(
  val completed: Int,
  val total: Int
)

data class UploadProgress(
  val uploaded: Int,
  val total: Int
)

data class StickerCreatorState(
  val step: StickerCreatorStep = StickerCreatorStep.Stickers,
  val stickers: List<CreatorSticker> = emptyList(),
  val coverId: String? = null,
  val title: String = "",
  val author: String = "",
  val emojiPickerStickerId: String? = null,
  val processing: ProcessingState? = null,
  val uploadProgress: UploadProgress? = null,
  val uploadedPack: UploadedStickerPack? = null,
  val importState: StickerImportState? = null,
  val preferFps: Boolean = false,
  val snackbar: String? = null,
  val dialog: StickerCreatorDialog = StickerCreatorDialog.None,
  val finishRequested: Boolean = false
) {
  val isStickersReady: Boolean
    get() = processing == null && stickers.isNotEmpty() && stickers.all { !it.emoji.isNullOrBlank() }

  val isDetailsReady: Boolean
    get() = title.isNotBlank() && author.isNotBlank()
}
