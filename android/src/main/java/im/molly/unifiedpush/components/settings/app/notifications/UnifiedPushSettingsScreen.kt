package im.molly.unifiedpush.components.settings.app.notifications

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import im.molly.unifiedpush.UnifiedPushDefaultDistributorLinkActivity
import im.molly.unifiedpush.model.MollySocket
import im.molly.unifiedpush.model.MollySocketPresets
import im.molly.unifiedpush.model.RegistrationStatus
import org.signal.appsettings.AppSettingsLazyColumn
import org.signal.appsettings.R as AppSettingsR
import org.signal.core.util.eventbus.EventBus
import org.signal.core.util.eventbus.ThreadMode
import org.signal.core.ui.compose.Dialogs
import org.signal.core.ui.compose.Dividers
import org.signal.core.ui.compose.Rows
import org.signal.core.ui.compose.Scaffolds
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.Texts
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.events.PushServiceEvent
import org.thoughtcrime.securesms.util.CommunicationActions

@Composable
fun UnifiedPushSettingsEntry(onNavigateBack: () -> Unit) {
  val context = LocalContext.current
  val application = context.applicationContext as Application
  val viewModel: UnifiedPushSettingsViewModel = viewModel { UnifiedPushSettingsViewModel(application) }
  val state by viewModel.state.collectAsStateWithLifecycle()

  var showServerDialog by remember { mutableStateOf(false) }
  var showQrScanner by remember { mutableStateOf(false) }

  val pickDistributor = rememberLauncherForActivityResult(UnifiedPushDefaultDistributorLinkActivity.Contract(useDefault = false)) { success ->
    if (success != true) {
      viewModel.selectFirstDistributor()
    } else {
      viewModel.refresh()
      viewModel.updateRegistration()
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  DisposableEffect(viewModel) {
    val subscription = EventBus.default.subscribe<PushServiceEvent>(ThreadMode.MAIN) {
      viewModel.refresh()
    }
    onDispose { subscription.unsubscribe() }
  }

  LaunchedEffect(viewModel) {
    viewModel.updateRegistration()
  }

  if (showQrScanner) {
    BackHandler { showQrScanner = false }
    MollySocketQrScannerEntry(
      onBack = { showQrScanner = false },
      onScanned = { data ->
        showQrScanner = false
        MollySocket.parseLink(Uri.parse(data))?.let(viewModel::setMollySocket)
      }
    )
    return
  }

  UnifiedPushSettingsScreen(
    state = state,
    onNavigateBack = onNavigateBack,
    onMollySocketRowClicked = { showServerDialog = true },
    onDistributorRowClicked = { pickDistributor.launch(Unit) },
    onCopyServerParameters = { viewModel.copyParamsToClipboard(context) },
    onCopyAccountId = { viewModel.copyAciToClipboard(context) },
    onTestConfiguration = {
      viewModel.pingMollySocket()
      Toast.makeText(context, context.getString(R.string.UnifiedPushSettingsFragment__a_test_notification_should_appear_in_a_few_moments), Toast.LENGTH_SHORT).show()
    }
  )

  if (showServerDialog) {
    Dialogs.BaseAlertDialog(
      onDismissRequest = { showServerDialog = false },
      title = { Text(stringResource(R.string.UnifiedPushSettingsFragment__mollysocket_server)) },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
        ) {
          Text(
            text = stringResource(AppSettingsR.string.NotificationsSettingsFragment__to_use_unifiedpush_you_need_access_to_a_mollysocket_server),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.size(12.dp))
          Texts.SectionHeader(stringResource(AppSettingsR.string.NotificationsSettingsFragment__public_mollysocket_servers))
          MollySocketPresets.servers.forEach { server ->
            Rows.TextRow(
              text = server.name,
              label = server.url,
              onClick = {
                showServerDialog = false
                viewModel.setMollySocket(server.toMollySocket())
              },
              modifier = Modifier.fillMaxWidth()
            )
          }
          TextButton(
            onClick = {
              showServerDialog = false
              CommunicationActions.openBrowserLink(context, context.getString(R.string.mollysocket_setup_url))
            },
            shapes = ButtonDefaults.shapes()
          ) {
            Text(stringResource(org.signal.core.ui.R.string.LearnMoreTextView_learn_more))
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            showServerDialog = false
            showQrScanner = true
          },
          shapes = ButtonDefaults.shapes()
        ) {
          Text(stringResource(AppSettingsR.string.NotificationsSettingsFragment__scan_qr_code))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showServerDialog = false },
          shapes = ButtonDefaults.shapes()
        ) {
          Text(stringResource(android.R.string.cancel))
        }
      },
      modifier = Modifier
    )
  }
}

@Composable
private fun UnifiedPushSettingsScreen(
  state: UnifiedPushSettingsState,
  onNavigateBack: () -> Unit,
  onMollySocketRowClicked: () -> Unit,
  onDistributorRowClicked: () -> Unit,
  onCopyServerParameters: () -> Unit,
  onCopyAccountId: () -> Unit,
  onTestConfiguration: () -> Unit
) {
  val lastError = state.lastError

  Scaffolds.Settings(
    title = stringResource(AppSettingsR.string.NotificationDeliveryMethod__unifiedpush),
    onNavigationClick = onNavigateBack,
    navigationIcon = SignalIcons.ArrowStart.imageVector,
    expandableTitle = true
  ) { paddingValues ->
    AppSettingsLazyColumn(scaffoldPadding = paddingValues) {
      item {
        Rows.TextRow(
          text = stringResource(R.string.UnifiedPushSettingsFragment__status),
          label = statusSummary(state)
        )
      }

      if (lastError != null) {
        item {
          Rows.TextRow(
            text = stringResource(R.string.UnifiedPushSettingsFragment__last_error),
            label = lastError
          )
        }
      }

      item {
        Rows.TextRow(
          text = stringResource(R.string.UnifiedPushSettingsFragment__mollysocket_server),
          label = if (state.airGapped) {
            stringResource(R.string.UnifiedPushSettingsFragment__mollysocket_server_air_gapped)
          } else {
            state.mollySocketUrl ?: "Error"
          },
          onClick = onMollySocketRowClicked
        )
      }

      if (state.nDistributors < 1) {
        item {
          Rows.TextRow(
            text = stringResource(R.string.UnifiedPushSettingsFragment__distributor_app),
            label = stringResource(R.string.UnifiedPushSettingsFragment__none_available)
          )
        }
      } else {
        item {
          Rows.TextRow(
            text = stringResource(R.string.UnifiedPushSettingsFragment__distributor_app),
            label = state.selected?.name ?: stringResource(R.string.UnifiedPushSettingsFragment__status_summary_distributor_not_selected),
            onClick = onDistributorRowClicked
          )
        }
      }

      item {
        Dividers.Default()
      }

      if (state.airGapped) {
        item {
          Rows.TextRow(
            text = stringResource(R.string.UnifiedPushSettingsFragment__server_parameters),
            label = stringResource(R.string.UnifiedPushSettingsFragment__tap_to_copy_to_clipboard),
            icon = SignalIcons.Copy.painter,
            enabled = state.serverParameters != null,
            onClick = onCopyServerParameters
          )
        }
      } else {
        item {
          Rows.TextRow(
            text = stringResource(R.string.UnifiedPushSettingsFragment__account_id),
            label = state.aci ?: stringResource(R.string.Recipient_unknown),
            icon = SignalIcons.Copy.painter,
            enabled = state.aci != null,
            onClick = onCopyAccountId
          )
        }

        item {
          Rows.TextRow(
            text = stringResource(R.string.UnifiedPushSettingsFragment__test_configuration),
            label = stringResource(R.string.UnifiedPushSettingsFragment__tap_to_request_a_test_notification_from_mollysocket),
            onClick = onTestConfiguration
          )
        }
      }
    }
  }
}

@Composable
private fun statusSummary(state: UnifiedPushSettingsState): String {
  val resId = when {
    state.nDistributors < 1 -> R.string.UnifiedPushSettingsFragment__status_summary_no_distributor
    state.selected == null -> R.string.UnifiedPushSettingsFragment__status_summary_distributor_not_selected
    state.selectedNotAck -> R.string.UnifiedPushSettingsFragment__status_summary_missing_endpoint
    state.endpoint == null -> R.string.UnifiedPushSettingsFragment__status_summary_missing_endpoint
    state.mollySocketUrl == null && !state.airGapped -> R.string.UnifiedPushSettingsFragment__status_summary_mollysocket_url_missing
    state.device == null -> R.string.UnifiedPushSettingsFragment__status_summary_linked_device_error
    else -> registrationStatusSummaryRes(state)
  }
  return stringResource(resId)
}

private fun registrationStatusSummaryRes(state: UnifiedPushSettingsState): Int {
  return if (state.airGapped) {
    when (state.registrationStatus) {
      RegistrationStatus.REGISTERED -> android.R.string.ok
      else -> R.string.UnifiedPushSettingsFragment__status_summary_air_gapped_pending
    }
  } else {
    when (state.registrationStatus) {
      RegistrationStatus.UNKNOWN,
      RegistrationStatus.PENDING -> R.string.UnifiedPushSettingsFragment__status_summary_pending

      RegistrationStatus.BAD_RESPONSE,
      RegistrationStatus.SERVER_ERROR -> R.string.UnifiedPushSettingsFragment__status_summary_bad_response

      RegistrationStatus.REGISTERED -> android.R.string.ok
      RegistrationStatus.FORBIDDEN_PASSWORD -> R.string.UnifiedPushSettingsFragment__status_summary_forbidden_password
      RegistrationStatus.FORBIDDEN_UUID -> R.string.UnifiedPushSettingsFragment__status_summary_forbidden_uuid
      RegistrationStatus.FORBIDDEN_ENDPOINT -> R.string.UnifiedPushSettingsFragment__status_summary_forbidden_endpoint
    }
  }
}
