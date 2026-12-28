package im.molly.unifiedpush.components.settings.app.notifications

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.kotlin.plusAssign
import io.reactivex.rxjava3.kotlin.subscribeBy
import org.signal.core.util.logging.Log

class MollySocketQrScannerViewModel : ViewModel() {

  private val _state = mutableStateOf(ScannerState(qrScanResult = null, indeterminateProgress = false))
  val state: State<ScannerState> = _state

  private val disposables = CompositeDisposable()

  fun clearResult() {
    _state.value = _state.value.copy(qrScanResult = null)
  }

  fun onQrScanned(data: String) {
    _state.value = state.value.copy(indeterminateProgress = true)

    disposables += MollySocketQrScanRepository.lookupQrLink(data)
      .observeOn(AndroidSchedulers.mainThread())
      .subscribeBy(
        onSuccess = { result ->
          _state.value = _state.value.copy(
            qrScanResult = result,
            indeterminateProgress = false
          )
        },
        onError = { throwable ->
          Log.w(TAG, "Failed to look up scanned QR link.", throwable)
          _state.value = _state.value.copy(
            qrScanResult = QrScanResult.NetworkError,
            indeterminateProgress = false
          )
        }
      )
  }

  fun onQrImageSelected(context: Context, uri: Uri) {
    _state.value = state.value.copy(indeterminateProgress = true)

    disposables += MollySocketQrScanRepository.scanImageUriForQrCode(context, uri)
      .observeOn(AndroidSchedulers.mainThread())
      .subscribeBy(
        onSuccess = { result ->
          _state.value = _state.value.copy(
            qrScanResult = result,
            indeterminateProgress = false
          )
        },
        onError = { throwable ->
          Log.w(TAG, "Failed to scan selected QR image.", throwable)
          _state.value = _state.value.copy(
            qrScanResult = QrScanResult.NetworkError,
            indeterminateProgress = false
          )
        }
      )
  }

  companion object {
    private val TAG = Log.tag(MollySocketQrScannerViewModel::class.java)
  }

  override fun onCleared() {
    disposables.clear()
  }

  data class ScannerState(
    val qrScanResult: QrScanResult?,
    val indeterminateProgress: Boolean
  )
}
