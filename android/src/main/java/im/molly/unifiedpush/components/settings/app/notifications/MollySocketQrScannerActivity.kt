@file:OptIn(ExperimentalPermissionsApi::class)

package im.molly.unifiedpush.components.settings.app.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import im.molly.unifiedpush.model.MollySocket
import kotlinx.coroutines.launch
import org.signal.camera.CameraScreenViewModel
import org.signal.core.ui.compose.Dialogs
import org.signal.core.ui.compose.PermissionController
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.theme.SignalTheme
import org.signal.core.ui.permissions.Permissions
import org.signal.core.util.permissions.PermissionCompat
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.components.settings.app.usernamelinks.main.QrImageSelectionActivity
import org.thoughtcrime.securesms.util.DynamicTheme
import org.signal.mediasend.R as MediaSendR

/**
 * Prompts the user to scan a MollySocket QR code. Uses the activity result to communicate the MollySocket link data that was found, or null if no valid deeplink were scanned.
 * See [Contract].
 */
class MollySocketQrScannerActivity : AppCompatActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    setContent {
      SignalTheme(isDarkMode = DynamicTheme.isDarkTheme(LocalContext.current)) {
        MollySocketQrScannerEntry(
          onBack = {
            setResult(RESULT_CANCELED)
            finish()
          },
          onScanned = { data ->
            setResult(RESULT_OK, Intent().setData(Uri.parse(data)))
            finish()
          }
        )
      }
    }
  }

  class Contract : ActivityResultContract<Unit, MollySocket?>() {
    override fun createIntent(context: Context, input: Unit): Intent {
      return Intent(context, MollySocketQrScannerActivity::class.java)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): MollySocket? {
      return if (resultCode == RESULT_OK) {
        intent?.data?.let(MollySocket::parseLink)
      } else {
        null
      }
    }
  }
}

/**
 * The MollySocket QR scanner, embedded in the settings detail pane (and hosted by [MollySocketQrScannerActivity]
 * when launched from legacy fragment screens).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MollySocketQrScannerEntry(
  onBack: () -> Unit,
  onScanned: (String) -> Unit
) {
  val context = LocalContext.current
  val viewModel: MollySocketQrScannerViewModel = viewModel()
  val state by viewModel.state

  val cameraViewModel: CameraScreenViewModel = viewModel { CameraScreenViewModel() }
  val cameraState by cameraViewModel.state

  val cameraPermission = remember {
    PermissionController(
      permission = Manifest.permission.CAMERA,
      permanentDenialMessage = MediaSendR.string.CameraXFragment_signal_needs_camera_access_scan_qr_code
    )
  }
  var hasCameraPermission by remember { mutableStateOf(Permissions.hasAll(context, Manifest.permission.CAMERA)) }
  val scope = rememberCoroutineScope()

  LifecycleResumeEffect(Unit) {
    hasCameraPermission = Permissions.hasAll(context, Manifest.permission.CAMERA)
    onPauseOrDispose {}
  }

  cameraPermission.Content()

  val galleryLauncher = rememberLauncherForActivityResult(QrImageSelectionActivity.Contract()) { uri ->
    if (uri != null) {
      viewModel.onQrImageSelected(context, uri)
    }
  }

  val galleryPermissionState = rememberMultiplePermissionsState(permissions = PermissionCompat.forImages().toList()) { grants ->
    if (grants.values.all { it }) {
      galleryLauncher.launch(Unit)
    } else {
      Toast.makeText(context, R.string.ChatWallpaperPreviewActivity__viewing_your_gallery_requires_the_storage_permission, Toast.LENGTH_SHORT).show()
    }
  }

  LaunchedEffect(cameraViewModel) {
    cameraViewModel.qrCodeDetected.collect { url ->
      viewModel.onQrScanned(url)
    }
  }

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = {},
        navigationIcon = {
          IconButton(
            onClick = onBack,
            shapes = IconButtonDefaults.shapes()
          ) {
            Icon(
              painter = SignalIcons.X.painter,
              contentDescription = stringResource(android.R.string.cancel)
            )
          }
        }
      )
    }
  ) { contentPadding ->
    MollySocketQrScanScreen(
      qrScanResult = state.qrScanResult,
      cameraState = cameraState,
      cameraEmitter = cameraViewModel::onEvent,
      onQrResultHandled = viewModel::clearResult,
      onOpenCameraClicked = {
        scope.launch {
          hasCameraPermission = cameraPermission.request()
        }
      },
      onOpenGalleryClicked = {
        if (galleryPermissionState.allPermissionsGranted) {
          galleryLauncher.launch(Unit)
        } else {
          galleryPermissionState.launchMultiplePermissionRequest()
        }
      },
      onDataFound = { data ->
        viewModel.clearResult()
        onScanned(data)
      },
      hasCameraPermission = hasCameraPermission,
      modifier = Modifier.padding(contentPadding)
    )

    if (state.indeterminateProgress) {
      Dialogs.IndeterminateProgressDialog()
    }
  }
}
