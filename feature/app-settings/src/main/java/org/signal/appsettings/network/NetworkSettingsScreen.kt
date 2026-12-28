/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.network

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.signal.appsettings.AppSettingsLazyColumn
import org.signal.appsettings.R
import org.signal.core.ui.compose.Dialogs
import org.signal.core.ui.compose.Dividers
import org.signal.core.ui.compose.Rows
import org.signal.core.ui.compose.Scaffolds
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.Texts

object NetworkSettingsTestTags {
  const val SCROLLER = "network_settings_scroller"
  const val ROW_CHECK_CONNECTION = "network_settings_row_check_connection"
  const val ROW_PROXY_TYPE = "network_settings_row_proxy_type"
  const val ROW_HOST = "network_settings_row_host"
  const val ROW_PORT = "network_settings_row_port"
  const val ROW_ORBOT = "network_settings_row_orbot"
}

@Composable
fun NetworkSettingsScreen(
  state: NetworkSettingsState,
  onEvent: (NetworkSettingsEvent) -> Unit,
  modifier: Modifier = Modifier
) {
  LifecycleResumeEffect(Unit) {
    onEvent(NetworkSettingsEvent.ScreenResumed)
    onPauseOrDispose {}
  }

  Scaffolds.Settings(
    title = stringResource(R.string.preferences__network),
    onNavigationClick = { onEvent(NetworkSettingsEvent.NavigateBackClicked) },
    navigationIcon = SignalIcons.ArrowStart.imageVector,
    modifier = modifier,
    expandableTitle = true
  ) { paddingValues ->
    AppSettingsLazyColumn(
      scaffoldPadding = paddingValues,
      modifier = Modifier.testTag(NetworkSettingsTestTags.SCROLLER)
    ) {
      item {
        val statusLabel = when (state.connectionTest) {
          ConnectionTestState.IDLE -> stringResource(R.string.NetworkSettingsScreen__tap_to_check_connection)
          ConnectionTestState.TESTING -> stringResource(R.string.NetworkSettingsScreen__connecting)
          ConnectionTestState.SUCCESS -> stringResource(R.string.NetworkSettingsScreen__online)
          ConnectionTestState.FAILURE -> stringResource(R.string.NetworkSettingsScreen__connection_failed)
        }
        Rows.TextRow(
          text = stringResource(R.string.NetworkSettingsScreen__check_connection),
          label = statusLabel,
          enabled = state.connectionTest != ConnectionTestState.TESTING,
          foregroundTint = when (state.connectionTest) {
            ConnectionTestState.FAILURE -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
          },
          onClick = { onEvent(NetworkSettingsEvent.CheckConnectionClicked) },
          modifier = Modifier.testTag(NetworkSettingsTestTags.ROW_CHECK_CONNECTION)
        )
      }

      item {
        Dividers.Default()
      }

      item {
        Texts.SectionHeader(stringResource(R.string.NetworkSettingsScreen__connection))
      }

      item {
        Rows.RadioListRow(
          text = stringResource(R.string.preferences_use_proxy),
          labels = stringArrayResource(R.array.NetworkSettingsScreen__proxy_entries),
          values = stringArrayResource(R.array.NetworkSettingsScreen__proxy_values),
          selectedValue = state.proxyType.code,
          onSelected = { onEvent(NetworkSettingsEvent.ProxyTypeSelected(NetworkProxyType.fromCode(it))) },
          modifier = Modifier.testTag(NetworkSettingsTestTags.ROW_PROXY_TYPE)
        )
      }

      if (state.proxyType == NetworkProxyType.SOCKS5) {
        item {
          Rows.TextRow(
            text = stringResource(R.string.NetworkSettingsScreen__host),
            label = state.socksHost,
            onClick = { onEvent(NetworkSettingsEvent.HostRowClicked) },
            modifier = Modifier.testTag(NetworkSettingsTestTags.ROW_HOST)
          )
        }

        item {
          Rows.TextRow(
            text = stringResource(R.string.NetworkSettingsScreen__port),
            label = state.socksPort,
            onClick = { onEvent(NetworkSettingsEvent.PortRowClicked) },
            modifier = Modifier.testTag(NetworkSettingsTestTags.ROW_PORT)
          )
        }

      }

      if (state.proxyType == NetworkProxyType.ORBOT) {
        item {
          Rows.TextRow(
            text = stringResource(R.string.NetworkSettingsScreen__open_orbot),
            label = if (state.orbotRunning) {
              stringResource(R.string.NetworkSettingsScreen__orbot_is_running)
            } else {
              stringResource(R.string.NetworkSettingsScreen__orbot_is_not_running)
            },
            icon = SignalIcons.Open.painter,
            foregroundTint = if (state.orbotAvailable && state.orbotRunning) {
              MaterialTheme.colorScheme.onSurface
            } else {
              MaterialTheme.colorScheme.error
            },
            onClick = { onEvent(NetworkSettingsEvent.OpenOrbotClicked) },
            modifier = Modifier.testTag(NetworkSettingsTestTags.ROW_ORBOT)
          )
        }
      }
    }
  }

  when (state.dialog) {
    NetworkSettingsDialog.NONE -> Unit

    NetworkSettingsDialog.EDIT_HOST -> {
      var value by rememberSaveable(state.dialog) { mutableStateOf(state.socksHost) }
      Dialogs.BaseAlertDialog(
        onDismissRequest = { onEvent(NetworkSettingsEvent.DialogDismissed) },
        title = { Text(stringResource(R.string.NetworkSettingsScreen__host)) },
        text = {
          Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = value,
              onValueChange = { value = it },
              singleLine = true,
              isError = state.dialogError != null,
              placeholder = { Text(stringResource(R.string.NetworkSettingsScreen__hostname_or_ip_address)) },
              modifier = Modifier.fillMaxWidth()
            )
            state.dialogError?.let { error ->
              Text(
                text = stringResource(
                  when (error) {
                    NetworkDialogError.INVALID_HOST -> R.string.NetworkSettingsScreen__invalid_host
                    NetworkDialogError.INVALID_PORT -> R.string.NetworkSettingsScreen__invalid_port
                  }
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
              )
            }
          }
        },
        confirmButton = {
          TextButton(
            onClick = { onEvent(NetworkSettingsEvent.HostConfirmed(value)) },
            shapes = ButtonDefaults.shapes()
          ) {
            Text(stringResource(R.string.NetworkSettingsScreen__ok))
          }
        },
        dismissButton = {
          TextButton(
            onClick = { onEvent(NetworkSettingsEvent.DialogDismissed) },
            shapes = ButtonDefaults.shapes()
          ) {
            Text(stringResource(R.string.NetworkSettingsScreen__cancel))
          }
        },
        modifier = Modifier
      )
    }

    NetworkSettingsDialog.EDIT_PORT -> {
      var value by rememberSaveable(state.dialog) { mutableStateOf(state.socksPort) }
      Dialogs.BaseAlertDialog(
        onDismissRequest = { onEvent(NetworkSettingsEvent.DialogDismissed) },
        title = { Text(stringResource(R.string.NetworkSettingsScreen__port)) },
        text = {
          Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = value,
              onValueChange = { value = it.filter(Char::isDigit).take(5) },
              singleLine = true,
              isError = state.dialogError != null,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.fillMaxWidth()
            )
            state.dialogError?.let { error ->
              Text(
                text = stringResource(
                  when (error) {
                    NetworkDialogError.INVALID_HOST -> R.string.NetworkSettingsScreen__invalid_host
                    NetworkDialogError.INVALID_PORT -> R.string.NetworkSettingsScreen__invalid_port
                  }
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
              )
            }
          }
        },
        confirmButton = {
          TextButton(
            onClick = { onEvent(NetworkSettingsEvent.PortConfirmed(value)) },
            shapes = ButtonDefaults.shapes()
          ) {
            Text(stringResource(R.string.NetworkSettingsScreen__ok))
          }
        },
        dismissButton = {
          TextButton(
            onClick = { onEvent(NetworkSettingsEvent.DialogDismissed) },
            shapes = ButtonDefaults.shapes()
          ) {
            Text(stringResource(R.string.NetworkSettingsScreen__cancel))
          }
        },
        modifier = Modifier
      )
    }

    NetworkSettingsDialog.ORBOT_MISSING -> {
      Dialogs.SimpleAlertDialog(
        title = stringResource(R.string.NetworkSettingsScreen__orbot_missing_title),
        body = stringResource(R.string.NetworkSettingsScreen__orbot_missing_body),
        dismiss = stringResource(R.string.NetworkSettingsScreen__cancel),
        onDeny = { onEvent(NetworkSettingsEvent.DialogDismissed) },
        onDismissRequest = { onEvent(NetworkSettingsEvent.DialogDismissed) },
        confirm = stringResource(R.string.NetworkSettingsScreen__get_orbot),
        onConfirm = { onEvent(NetworkSettingsEvent.GetOrbotClicked) }
      )
    }

    NetworkSettingsDialog.ORBOT_NOT_RUNNING -> {
      Dialogs.SimpleAlertDialog(
        title = stringResource(R.string.NetworkSettingsScreen__orbot_not_running_title),
        body = stringResource(R.string.NetworkSettingsScreen__orbot_not_running_body),
        dismiss = stringResource(R.string.NetworkSettingsScreen__cancel),
        onDeny = { onEvent(NetworkSettingsEvent.DialogDismissed) },
        onDismissRequest = { onEvent(NetworkSettingsEvent.DialogDismissed) },
        confirm = stringResource(R.string.NetworkSettingsScreen__open_orbot),
        onConfirm = { onEvent(NetworkSettingsEvent.OpenOrbotClicked) }
      )
    }
  }
}
