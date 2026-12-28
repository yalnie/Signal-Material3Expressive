package org.thoughtcrime.securesms.stickers.telegram

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.signal.core.ui.compose.BottomSheets
import org.signal.core.ui.compose.Dialogs
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.theme.SignalTheme
import org.thoughtcrime.securesms.PassphraseRequiredActivity
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.stickers.creator.StickerCreatorActivity

/**
 * Handles t.me/addstickers and t.me/addemoji links without sending the user to Telegram.
 * Shows a bottom sheet with "Import to Signal" and "Open in…". Importing uses a clearly
 * disclosed third-party service because Telegram has no public tokenless sticker API.
 */
class TelegramStickerLinkActivity : PassphraseRequiredActivity() {

  override fun onCreate(savedInstanceState: Bundle?, ready: Boolean) {
    super.onCreate(savedInstanceState, ready)

    val link = TelegramStickerLink.parse(intent.data)
    if (link == null) {
      finish()
      return
    }

    setContent {
      var showWarning by remember { mutableStateOf(false) }

      SignalTheme {
        TelegramStickerLinkSheet(
          link = link,
          onDismissRequest = { finish() },
          onImportClick = { showWarning = true },
          onOpenInClick = {
            openInOtherApp(link)
            finish()
          }
        )

        if (showWarning) {
          Dialogs.SimpleAlertDialog(
            title = stringResource(R.string.TelegramStickerLink_third_party_title),
            body = stringResource(R.string.TelegramStickerLink_third_party_body, TelegramStickerImporter.THIRD_PARTY_HOST),
            confirm = stringResource(R.string.TelegramStickerLink_continue),
            dismiss = stringResource(android.R.string.cancel),
            onConfirm = {
              showWarning = false
              startActivity(StickerCreatorActivity.createTelegramImportIntent(this, link.canonicalUri.toString()))
              finish()
            },
            onDeny = { showWarning = false },
            onDismissRequest = { showWarning = false }
          )
        }
      }
    }
  }

  private fun openInOtherApp(link: TelegramStickerLink) {
    val openIntent = Intent(Intent.ACTION_VIEW, link.sourceUri).apply {
      addCategory(Intent.CATEGORY_BROWSABLE)
    }
    val chooser = Intent.createChooser(openIntent, getString(R.string.TelegramStickerLink_open_in)).apply {
      putExtra(
        Intent.EXTRA_EXCLUDE_COMPONENTS,
        arrayOf<Parcelable>(ComponentName(this@TelegramStickerLinkActivity, TelegramStickerLinkActivity::class.java))
      )
    }

    try {
      startActivity(chooser)
    } catch (e: ActivityNotFoundException) {
      Toast.makeText(this, R.string.TelegramStickerLink_no_app, Toast.LENGTH_SHORT).show()
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelegramStickerLinkSheet(
  link: TelegramStickerLink,
  onDismissRequest: () -> Unit,
  onImportClick: () -> Unit,
  onOpenInClick: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEmoji = link.kind == TelegramStickerLink.Kind.Emoji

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
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(48.dp)
        ) {
          Icon(
            imageVector = if (isEmoji) SignalIcons.Emoji.imageVector else SignalIcons.StickerPack.imageVector,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(12.dp)
          )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
          verticalArrangement = Arrangement.spacedBy(2.dp),
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = stringResource(
              if (isEmoji) R.string.TelegramStickerLink_title_emoji else R.string.TelegramStickerLink_title_stickers
            ),
            style = MaterialTheme.typography.titleLarge
          )
          Text(
            text = "t.me/${link.kind.path}/${link.setName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.size(20.dp))

      LinkActionRow(
        icon = SignalIcons.StickerPackPlus,
        title = stringResource(R.string.TelegramStickerLink_import),
        subtitle = stringResource(R.string.TelegramStickerLink_import_description),
        onClick = onImportClick
      )

      LinkActionRow(
        icon = SignalIcons.Open,
        title = stringResource(R.string.TelegramStickerLink_open_in),
        subtitle = stringResource(R.string.TelegramStickerLink_open_in_description),
        onClick = onOpenInClick
      )
    }
  }
}

@Composable
private fun LinkActionRow(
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
