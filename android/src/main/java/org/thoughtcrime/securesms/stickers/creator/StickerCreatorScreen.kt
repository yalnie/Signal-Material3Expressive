package org.thoughtcrime.securesms.stickers.creator

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.signal.core.ui.compose.BottomSheets
import org.signal.core.ui.compose.Buttons
import org.signal.core.ui.compose.Dialogs
import org.signal.core.ui.compose.Rows
import org.signal.core.ui.compose.Scaffolds
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.Snackbars
import org.signal.core.ui.compose.TextFields
import org.signal.core.ui.compose.theme.SignalTheme
import org.signal.emoji.EmojiText
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.stickers.creator.StickerCreatorViewModel.Companion.MAX_STICKERS
import org.signal.core.ui.R as CoreUiR

@Composable
fun StickerCreatorScreen(
  state: StickerCreatorState,
  onBack: () -> Unit,
  onAddImages: () -> Unit,
  onRemoveSticker: (String) -> Unit,
  onSetCover: (String) -> Unit,
  onEmojiClicked: (String) -> Unit,
  onTitleChange: (String) -> Unit,
  onAuthorChange: (String) -> Unit,
  onNextFromStickers: () -> Unit,
  onNextFromDetails: () -> Unit,
  onPreferFpsChange: (Boolean) -> Unit,
  onConfirmCreate: () -> Unit,
  onConfirmDiscard: () -> Unit,
  onDialogDismissed: () -> Unit,
  onSnackbarDismissed: () -> Unit,
  onCancelUpload: () -> Unit,
  onRetryImport: () -> Unit,
  onCancelImport: () -> Unit,
  onCopyLink: () -> Unit,
  onShareLink: () -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier
) {
  Scaffolds.Settings(
    title = stringResource(
      if (state.step == StickerCreatorStep.Importing) R.string.StickerCreator_import_title else R.string.StickerCreator_title
    ),
    onNavigationClick = onBack,
    navigationIcon = SignalIcons.ArrowStart.imageVector,
    navigationContentDescription = stringResource(CoreUiR.string.DefaultTopAppBar__navigate_up_content_description),
    snackbarHost = {
      Snackbars.Host(
        message = state.snackbar,
        onDismissed = onSnackbarDismissed
      )
    },
    bottomBar = {
      CreatorBottomBar(
        step = state.step,
        state = state,
        onBack = onBack,
        onNextFromStickers = onNextFromStickers,
        onNextFromDetails = onNextFromDetails,
        onCancelUpload = onCancelUpload,
        onRetryImport = onRetryImport,
        onCancelImport = onCancelImport,
        onDone = onDone
      )
    },
    modifier = modifier
  ) { padding ->
    when (state.step) {
      StickerCreatorStep.Stickers -> StickersStep(
        state = state,
        onAddImages = onAddImages,
        onRemoveSticker = onRemoveSticker,
        onEmojiClicked = onEmojiClicked,
        onPreferFpsChange = onPreferFpsChange,
        modifier = Modifier.padding(padding)
      )

      StickerCreatorStep.Details -> DetailsStep(
        state = state,
        onTitleChange = onTitleChange,
        onAuthorChange = onAuthorChange,
        onSetCover = onSetCover,
        modifier = Modifier.padding(padding)
      )

      StickerCreatorStep.Uploading -> UploadingStep(
        state = state,
        modifier = Modifier.padding(padding)
      )

      StickerCreatorStep.Importing -> ImportingStep(
        importState = state.importState,
        modifier = Modifier.padding(padding)
      )

      StickerCreatorStep.Share -> ShareStep(
        state = state,
        onCopyLink = onCopyLink,
        onShareLink = onShareLink,
        modifier = Modifier.padding(padding)
      )
    }
  }

  when (val dialog = state.dialog) {
    StickerCreatorDialog.None -> Unit

    StickerCreatorDialog.ConfirmCreate -> {
      Dialogs.SimpleAlertDialog(
        title = stringResource(R.string.StickerCreator_confirm_title),
        body = stringResource(R.string.StickerCreator_confirm_body),
        confirm = stringResource(R.string.StickerCreator_create),
        dismiss = stringResource(android.R.string.cancel),
        onConfirm = onConfirmCreate,
        onDeny = onDialogDismissed,
        onDismissRequest = onDialogDismissed
      )
    }

    StickerCreatorDialog.ConfirmDiscard -> {
      Dialogs.SimpleAlertDialog(
        title = stringResource(R.string.StickerCreator_discard_title),
        body = stringResource(R.string.StickerCreator_discard_body),
        confirm = stringResource(R.string.StickerCreator_discard),
        confirmColor = MaterialTheme.colorScheme.error,
        dismiss = stringResource(R.string.StickerCreator_keep_editing),
        onConfirm = onConfirmDiscard,
        onDeny = onDialogDismissed,
        onDismissRequest = onDialogDismissed
      )
    }

    is StickerCreatorDialog.Error -> {
      Dialogs.SimpleAlertDialog(
        title = stringResource(R.string.StickerCreator_title),
        body = dialog.message,
        confirm = stringResource(android.R.string.ok),
        onConfirm = onDialogDismissed,
        onDismissRequest = onDialogDismissed
      )
    }
  }
}

@Composable
private fun CreatorBottomBar(
  step: StickerCreatorStep,
  state: StickerCreatorState,
  onBack: () -> Unit,
  onNextFromStickers: () -> Unit,
  onNextFromDetails: () -> Unit,
  onCancelUpload: () -> Unit,
  onRetryImport: () -> Unit,
  onCancelImport: () -> Unit,
  onDone: () -> Unit
) {
  when (step) {
    StickerCreatorStep.Stickers -> {
      CreatorBottomBarSurface {
        Buttons.LargePrimary(
          onClick = onNextFromStickers,
          enabled = state.isStickersReady,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(stringResource(R.string.StickerCreator_next))
        }
      }
    }

    StickerCreatorStep.Details -> {
      CreatorBottomBarSurface {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Buttons.LargeTonal(
            onClick = onBack,
            modifier = Modifier.weight(1f)
          ) {
            Text(stringResource(R.string.StickerCreator_back))
          }

          Buttons.LargePrimary(
            onClick = onNextFromDetails,
            enabled = state.isDetailsReady,
            modifier = Modifier.weight(1f)
          ) {
            Text(stringResource(R.string.StickerCreator_create))
          }
        }
      }
    }

    StickerCreatorStep.Uploading -> {
      CreatorBottomBarSurface {
        Buttons.LargeTonal(
          onClick = onCancelUpload,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(stringResource(R.string.StickerCreator_cancel))
        }
      }
    }

    StickerCreatorStep.Importing -> {
      CreatorBottomBarSurface {
        if (state.importState is StickerImportState.Failed) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Buttons.LargeTonal(
              onClick = onCancelImport,
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(R.string.StickerCreator_import_close))
            }

            Buttons.LargePrimary(
              onClick = onRetryImport,
              modifier = Modifier.weight(1f)
            ) {
              Text(stringResource(R.string.StickerCreator_import_retry))
            }
          }
        } else {
          Buttons.LargeTonal(
            onClick = onCancelImport,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(stringResource(R.string.StickerCreator_cancel))
          }
        }
      }
    }

    StickerCreatorStep.Share -> {
      CreatorBottomBarSurface {
        Buttons.LargePrimary(
          onClick = onDone,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(stringResource(R.string.StickerCreator_done))
        }
      }
    }
  }
}

@Composable
private fun CreatorBottomBarSurface(content: @Composable () -> Unit) {
  Surface(color = MaterialTheme.colorScheme.background) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      content()
    }
  }
}

@Composable
private fun StickersStep(
  state: StickerCreatorState,
  onAddImages: () -> Unit,
  onRemoveSticker: (String) -> Unit,
  onEmojiClicked: (String) -> Unit,
  onPreferFpsChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier.fillMaxSize()) {
    Text(
      text = stringResource(R.string.StickerCreator_stickers_title),
      style = MaterialTheme.typography.headlineSmall,
      modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)
    )
    Text(
      text = stringResource(R.string.StickerCreator_stickers_description, MAX_STICKERS),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )

    Rows.ToggleRow(
      checked = state.preferFps,
      text = stringResource(R.string.StickerCreator_prefer_fps),
      label = stringResource(R.string.StickerCreator_prefer_fps_label),
      onCheckChanged = onPreferFpsChange,
      enabled = state.processing == null
    )

    state.processing?.let { progress ->
      ProcessingRow(progress)
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 108.dp),
      contentPadding = PaddingValues(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      items(
        items = state.stickers,
        key = { it.id }
      ) { sticker ->
        StickerTile(
          sticker = sticker,
          isCover = sticker.id == state.coverId,
          onClick = { onEmojiClicked(sticker.id) },
          onRemove = { onRemoveSticker(sticker.id) }
        )
      }

      item(key = "add") {
        AddStickerTile(
          enabled = state.processing == null && state.stickers.size < MAX_STICKERS,
          onClick = onAddImages
        )
      }
    }
  }
}

@Composable
private fun ProcessingRow(progress: ProcessingState) {
  val fraction = if (progress.total > 0) progress.completed.toFloat() / progress.total else 0f

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
  ) {
    LinearWavyProgressIndicator(
      trackColor = MaterialTheme.colorScheme.secondaryContainer,
      progress = { fraction },
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp, bottom = 8.dp)
    )
    Text(
      text = stringResource(R.string.StickerCreator_processing_images, progress.completed, progress.total),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
private fun StickerTile(
  sticker: CreatorSticker,
  isCover: Boolean,
  onClick: () -> Unit,
  onRemove: () -> Unit
) {
  val shape = RoundedCornerShape(20.dp)

  Box(
    modifier = Modifier
      .aspectRatio(1f)
      .clip(shape)
      .background(SignalTheme.colors.colorSurface2)
      .clickable(
        onClickLabel = stringResource(R.string.StickerCreator_pick_emoji),
        onClick = onClick
      )
  ) {
    StickerImage(
      bytes = sticker.bytes,
      modifier = Modifier
        .fillMaxSize()
        .padding(10.dp)
    )

    if (isCover) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(6.dp)
      ) {
        Text(
          text = stringResource(R.string.StickerCreator_cover_badge),
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
      }
    }

    IconButton(
      onClick = onRemove,
      shapes = IconButtonDefaults.shapes(),
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(4.dp)
        .size(36.dp)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
    ) {
      Icon(
        imageVector = SignalIcons.X.imageVector,
        contentDescription = stringResource(R.string.StickerCreator_remove_sticker),
        modifier = Modifier.size(18.dp)
      )
    }

    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      shadowElevation = 2.dp,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(6.dp)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(40.dp)
      ) {
        val emoji = sticker.emoji
        if (!emoji.isNullOrBlank()) {
          EmojiText(
            text = emoji,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp)
          )
        } else {
          Icon(
            imageVector = SignalIcons.EmojiPlus.imageVector,
            contentDescription = stringResource(R.string.StickerCreator_pick_emoji),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun AddStickerTile(
  enabled: Boolean,
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(20.dp),
    color = SignalTheme.colors.colorSurface2,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.aspectRatio(1f)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .padding(8.dp)
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = SignalIcons.AlbumPlus.imageVector,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(28.dp)
        )
        Text(
          text = stringResource(R.string.StickerCreator_add_images),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}

@Composable
private fun DetailsStep(
  state: StickerCreatorState,
  onTitleChange: (String) -> Unit,
  onAuthorChange: (String) -> Unit,
  onSetCover: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val coverBytes = state.stickers.firstOrNull { it.id == state.coverId }?.bytes ?: state.stickers.firstOrNull()?.bytes

  Column(
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp)
  ) {
    Text(
      text = stringResource(R.string.StickerCreator_details_title),
      style = MaterialTheme.typography.headlineSmall
    )

    PackPreview(
      title = state.title,
      author = state.author,
      stickerCount = state.stickers.size,
      coverBytes = coverBytes
    )

    TextFields.TextField(
      value = state.title,
      onValueChange = onTitleChange,
      label = { Text(stringResource(R.string.StickerCreator_title_label)) },
      singleLine = true,
      keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
      modifier = Modifier.fillMaxWidth()
    )

    TextFields.TextField(
      value = state.author,
      onValueChange = onAuthorChange,
      label = { Text(stringResource(R.string.StickerCreator_author_label)) },
      singleLine = true,
      keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
      modifier = Modifier.fillMaxWidth()
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = stringResource(R.string.StickerCreator_cover_label),
        style = MaterialTheme.typography.titleMedium
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
      ) {
        items(
          items = state.stickers,
          key = { it.id }
        ) { sticker ->
          CoverChoice(
            sticker = sticker,
            selected = sticker.id == state.coverId,
            onClick = { onSetCover(sticker.id) }
          )
        }
      }
    }
  }
}

@Composable
private fun CoverChoice(
  sticker: CreatorSticker,
  selected: Boolean,
  onClick: () -> Unit
) {
  val shape = RoundedCornerShape(16.dp)

  Box(
    modifier = Modifier
      .size(72.dp)
      .clip(shape)
      .background(SignalTheme.colors.colorSurface2)
      .border(
        width = if (selected) 3.dp else 1.dp,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        shape = shape
      )
      .selectable(
        selected = selected,
        role = Role.RadioButton,
        onClick = onClick
      )
      .padding(6.dp)
  ) {
    StickerImage(
      bytes = sticker.bytes,
      modifier = Modifier.fillMaxSize()
    )
  }
}

@Composable
private fun PackPreview(
  title: String,
  author: String,
  stickerCount: Int,
  coverBytes: ByteArray?
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = SignalTheme.colors.colorSurface2,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(16.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.size(88.dp)
      ) {
        if (coverBytes != null) {
          StickerImage(
            bytes = coverBytes,
            modifier = Modifier
              .fillMaxSize()
              .padding(8.dp)
          )
        } else {
          Box(modifier = Modifier.fillMaxSize())
        }
      }

      Spacer(modifier = Modifier.width(16.dp))

      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = title.ifBlank { stringResource(R.string.StickerCreator_title_label) },
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = author.ifBlank { stringResource(R.string.StickerCreator_author_label) },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = pluralStringResource(R.plurals.StickerCreator_sticker_count, stickerCount, stickerCount),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun ImportingStep(
  importState: StickerImportState?,
  modifier: Modifier = Modifier
) {
  Column(
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .padding(32.dp)
  ) {
    when (importState) {
      null, is StickerImportState.InProgress -> {
        val progress = (importState as? StickerImportState.InProgress)?.progress

        Icon(
          imageVector = SignalIcons.StickerPack.imageVector,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = stringResource(R.string.StickerCreator_import_title),
          style = MaterialTheme.typography.headlineSmall,
          textAlign = TextAlign.Center
        )

        val packTitle = progress?.packTitle
        if (!packTitle.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = packTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(32.dp))

        if (progress == null || progress.phase == StickerImportPhase.LoadingPack) {
          LinearWavyProgressIndicator(
            trackColor = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.StickerCreator_import_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          val fraction = if (progress.total > 0) progress.completed.toFloat() / progress.total else 0f
          LinearWavyProgressIndicator(
            trackColor = MaterialTheme.colorScheme.secondaryContainer,
            progress = { fraction },
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.StickerCreator_import_converting, progress.completed, progress.total),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      is StickerImportState.Failed -> {
        Icon(
          imageVector = SignalIcons.ErrorCircleOutline.imageVector,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = stringResource(R.string.StickerCreator_import_failed_title),
          style = MaterialTheme.typography.headlineSmall,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = importState.error.message(),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}

@Composable
private fun StickerImportError.message(): String {
  return stringResource(
    when (this) {
      StickerImportError.Network -> R.string.StickerCreator_import_error_network
      StickerImportError.NotFound -> R.string.StickerCreator_import_error_not_found
      StickerImportError.Empty -> R.string.StickerCreator_import_error_empty
      StickerImportError.InvalidResponse -> R.string.StickerCreator_import_error_invalid
      StickerImportError.InvalidLink -> R.string.StickerCreator_import_error_invalid_link
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerAddSourceSheet(
  onDismissRequest: () -> Unit,
  onPickPhotos: () -> Unit,
  onPickFiles: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  BottomSheets.BottomSheet(
    onDismissRequest = onDismissRequest,
    sheetState = sheetState
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
    ) {
      Text(
        text = stringResource(R.string.StickerCreator_add_source_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
      )

      AddSourceRow(
        icon = SignalIcons.AlbumPlus,
        title = stringResource(R.string.StickerCreator_add_source_photos),
        subtitle = stringResource(R.string.StickerCreator_add_source_photos_description),
        onClick = onPickPhotos
      )

      AddSourceRow(
        icon = SignalIcons.File,
        title = stringResource(R.string.StickerCreator_add_source_files),
        subtitle = stringResource(R.string.StickerCreator_add_source_files_description),
        onClick = onPickFiles
      )
    }
  }
}

@Composable
private fun AddSourceRow(
  icon: SignalIcons,
  title: String,
  subtitle: String,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(vertical = 12.dp)
  ) {
    Icon(
      imageVector = icon.imageVector,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(24.dp)
    )
    Spacer(modifier = Modifier.width(16.dp))
    Column(
      verticalArrangement = Arrangement.spacedBy(2.dp),
      modifier = Modifier.weight(1f)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun UploadingStep(
  state: StickerCreatorState,
  modifier: Modifier = Modifier
) {
  Column(
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .padding(32.dp)
  ) {
    Text(
      text = stringResource(R.string.StickerCreator_uploading_title),
      style = MaterialTheme.typography.headlineSmall,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    val progress = state.uploadProgress
    if (progress == null) {
      LinearWavyProgressIndicator(
        trackColor = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.StickerCreator_uploading_preparing),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    } else {
      val fraction = if (progress.total > 0) progress.uploaded.toFloat() / progress.total else 0f
      LinearWavyProgressIndicator(
        trackColor = MaterialTheme.colorScheme.secondaryContainer,
        progress = { fraction },
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.StickerCreator_uploading_progress, progress.uploaded, progress.total),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun ShareStep(
  state: StickerCreatorState,
  onCopyLink: () -> Unit,
  onShareLink: () -> Unit,
  modifier: Modifier = Modifier
) {
  val pack = state.uploadedPack ?: return
  val coverBytes = state.stickers.firstOrNull { it.id == state.coverId }?.bytes ?: state.stickers.firstOrNull()?.bytes

  Column(
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp)
  ) {
    Text(
      text = stringResource(R.string.StickerCreator_share_title),
      style = MaterialTheme.typography.headlineSmall,
      textAlign = TextAlign.Center
    )

    Text(
      text = stringResource(R.string.StickerCreator_share_description),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center
    )

    PackPreview(
      title = state.title,
      author = state.author,
      stickerCount = state.stickers.size,
      coverBytes = coverBytes
    )

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      items(
        items = state.stickers,
        key = { it.id }
      ) { sticker ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SignalTheme.colors.colorSurface2,
          modifier = Modifier.size(64.dp)
        ) {
          StickerImage(
            bytes = sticker.bytes,
            modifier = Modifier
              .fillMaxSize()
              .padding(6.dp)
          )
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = SignalTheme.colors.colorSurface2,
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = pack.shareLink,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(16.dp)
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Buttons.LargeTonal(
        onClick = onCopyLink,
        modifier = Modifier.weight(1f)
      ) {
        Text(stringResource(R.string.StickerCreator_copy_link))
      }

      Buttons.LargeTonal(
        onClick = onShareLink,
        modifier = Modifier.weight(1f)
      ) {
        Text(stringResource(R.string.StickerCreator_share_link))
      }
    }
  }
}

@Composable
private fun StickerImage(
  bytes: ByteArray,
  modifier: Modifier = Modifier
) {
  val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = bytes) {
    value = withContext(Dispatchers.Default) {
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }
  }

  val image = bitmap
  if (image != null) {
    Image(
      bitmap = image,
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = modifier
    )
  } else {
    Box(modifier = modifier)
  }
}
