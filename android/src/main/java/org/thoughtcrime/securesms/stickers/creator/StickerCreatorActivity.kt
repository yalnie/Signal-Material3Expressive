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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.signal.core.ui.compose.theme.SignalTheme
import org.signal.core.util.Util
import org.signal.emoji.EmojiPickerSheet
import org.thoughtcrime.securesms.PassphraseRequiredActivity
import org.thoughtcrime.securesms.mediakeyboard.SignalEmojiPicker

class StickerCreatorActivity : PassphraseRequiredActivity() {

  companion object {
    @JvmStatic
    fun createIntent(context: Context): Intent = Intent(context, StickerCreatorActivity::class.java)
  }

  private val viewModel: StickerCreatorViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?, ready: Boolean) {
    super.onCreate(savedInstanceState, ready)

    setContent {
      val state by viewModel.state.collectAsStateWithLifecycle()
      val context = LocalContext.current

      val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(StickerCreatorViewModel.MAX_PICK_BATCH)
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
          onAddImages = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          onRemoveSticker = viewModel::removeSticker,
          onSetCover = viewModel::setCover,
          onEmojiClicked = viewModel::onEmojiClicked,
          onTitleChange = viewModel::setTitle,
          onAuthorChange = viewModel::setAuthor,
          onNextFromStickers = viewModel::onNextFromStickers,
          onNextFromDetails = viewModel::onNextFromDetails,
          onConfirmCreate = viewModel::onConfirmCreate,
          onConfirmDiscard = viewModel::onConfirmDiscard,
          onDialogDismissed = viewModel::onDialogDismissed,
          onSnackbarDismissed = viewModel::onSnackbarDismissed,
          onCancelUpload = viewModel::onCancelUpload,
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

        if (state.emojiPickerStickerId != null) {
          EmojiPickerSheet(onDismissRequest = viewModel::onEmojiPickerDismissed) {
            SignalEmojiPicker(onEmojiSelected = viewModel::onEmojiSelected)
          }
        }
      }
    }
  }
}
