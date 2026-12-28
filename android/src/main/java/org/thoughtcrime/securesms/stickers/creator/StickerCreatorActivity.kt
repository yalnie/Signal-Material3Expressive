package org.thoughtcrime.securesms.stickers.creator

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.signal.core.ui.compose.theme.SignalTheme
import org.signal.core.util.Util
import org.signal.emoji.EmojiPickerSheet
import org.thoughtcrime.securesms.PassphraseRequiredActivity
import org.thoughtcrime.securesms.mediakeyboard.SignalEmojiPicker

class StickerCreatorActivity : PassphraseRequiredActivity() {

  companion object {
    private const val EXTRA_IMPORT_URL = "import_url"

    private val FILE_MIME_TYPES = arrayOf(
      "image/*",
      "video/*",
      "application/x-tgsticker",
      "application/gzip",
      "application/octet-stream"
    )

    @JvmStatic
    fun createIntent(context: Context): Intent = Intent(context, StickerCreatorActivity::class.java)

    @JvmStatic
    fun createTelegramImportIntent(context: Context, url: String): Intent {
      return createIntent(context).putExtra(EXTRA_IMPORT_URL, url)
    }
  }

  private val viewModel: StickerCreatorViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?, ready: Boolean) {
    super.onCreate(savedInstanceState, ready)

    val importUrl = intent.getStringExtra(EXTRA_IMPORT_URL)
    val currentState = viewModel.state.value
    if (importUrl != null &&
      currentState.step == StickerCreatorStep.Stickers &&
      currentState.stickers.isEmpty() &&
      currentState.importState == null
    ) {
      viewModel.startTelegramImport(importUrl)
    }

    setContent {
      val state by viewModel.state.collectAsStateWithLifecycle()
      val context = LocalContext.current
      var showAddSourceSheet by rememberSaveable { mutableStateOf(false) }

      val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(StickerCreatorViewModel.MAX_PICK_BATCH)
      ) { uris ->
        viewModel.onImagesSelected(uris)
      }

      val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
      ) { uris ->
        viewModel.onImagesSelected(uris)
      }

      BackHandler {
        viewModel.onBackPressed()
      }

      LaunchedEffect(state.finishRequested) {
        if (state.finishRequested) {
          finish()
        }
      }

      SignalTheme {
        StickerCreatorScreen(
          state = state,
          onBack = viewModel::onBackPressed,
          onAddImages = { showAddSourceSheet = true },
          onRemoveSticker = viewModel::removeSticker,
          onSetCover = viewModel::setCover,
          onEmojiClicked = viewModel::onEmojiClicked,
          onTitleChange = viewModel::setTitle,
          onAuthorChange = viewModel::setAuthor,
          onNextFromStickers = viewModel::onNextFromStickers,
          onNextFromDetails = viewModel::onNextFromDetails,
          onPreferFpsChange = viewModel::setPreferFps,
          onConfirmCreate = viewModel::onConfirmCreate,
          onConfirmDiscard = viewModel::onConfirmDiscard,
          onDialogDismissed = viewModel::onDialogDismissed,
          onSnackbarDismissed = viewModel::onSnackbarDismissed,
          onCancelUpload = viewModel::onCancelUpload,
          onRetryImport = viewModel::retryTelegramImport,
          onCancelImport = viewModel::onCancelImport,
          onCopyLink = {
            state.uploadedPack?.let { pack ->
              Util.copyToClipboard(context, pack.shareLink)
              viewModel.onLinkCopied()
            }
          },
          onShareLink = {
            state.uploadedPack?.let { pack ->
              val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, pack.shareLink)
              }
              context.startActivity(Intent.createChooser(shareIntent, null))
            }
          },
          onDone = { finish() }
        )

        if (showAddSourceSheet) {
          StickerAddSourceSheet(
            onDismissRequest = { showAddSourceSheet = false },
            onPickPhotos = {
              showAddSourceSheet = false
              imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            onPickFiles = {
              showAddSourceSheet = false
              filePicker.launch(FILE_MIME_TYPES)
            }
          )
        }

        if (state.emojiPickerStickerId != null) {
          EmojiPickerSheet(onDismissRequest = viewModel::onEmojiPickerDismissed) {
            SignalEmojiPicker(onEmojiSelected = viewModel::onEmojiSelected)
          }
        }
      }
    }
  }
}
