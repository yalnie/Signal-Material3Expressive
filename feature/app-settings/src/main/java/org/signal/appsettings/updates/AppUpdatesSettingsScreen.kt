/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.appsettings.updates

import android.text.format.DateUtils
import androidx.annotation.VisibleForTesting
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.signal.appsettings.AppSettingsLazyColumn
import org.signal.appsettings.R
import org.signal.core.ui.compose.DayNightPreviews
import org.signal.core.ui.compose.Rows
import org.signal.core.ui.compose.Scaffolds
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.SignalPreviewWrapper
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@VisibleForTesting
object AppUpdatesSettingsTestTags {
  const val SCROLLER = "scroller"
  const val ROW_AUTO_UPDATE = "row-auto-update"
  const val ROW_CHECK_FOR_UPDATES = "row-check-for-updates"
  const val ROW_VERSION = "row-version"
}

/**
 * Settings around app updates. Builds without the in-app updater are directed to their app store instead.
 */
@Composable
fun AppUpdatesSettingsScreen(
  state: AppUpdatesSettingsState,
  onEvent: (AppUpdatesSettingsEvent) -> Unit,
  modifier: Modifier = Modifier
) {
  LifecycleResumeEffect(Unit) {
    onEvent(AppUpdatesSettingsEvent.ScreenResumed)
    onPauseOrDispose {}
  }

  Scaffolds.Settings(
    title = stringResource(R.string.preferences_app_updates__title),
    onNavigationClick = { onEvent(AppUpdatesSettingsEvent.NavigateBackClicked) },
    navigationIcon = SignalIcons.ArrowStart.imageVector,
    modifier = modifier,
    expandableTitle = true
  ) { paddingValues ->
    AppSettingsLazyColumn(
      scaffoldPadding = paddingValues,
      modifier = Modifier.testTag(AppUpdatesSettingsTestTags.SCROLLER)
    ) {
      if (!state.isAutoUpdateSupported) {
        item {
          Rows.TextRow(
            text = {
              Text(
                text = stringResource(R.string.HelpSettingsFragment_for_updates_please_check_your_app_store),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          )
        }
      }

      item {
        Rows.TextRow(
          text = stringResource(R.string.HelpSettingsFragment__version),
          label = state.versionName,
          modifier = Modifier.testTag(AppUpdatesSettingsTestTags.ROW_VERSION)
        )
      }

      if (state.isAutoUpdateSupported) {
        item {
          Rows.ToggleRow(
            checked = state.autoUpdateEnabled,
            text = stringResource(R.string.preferences__autoupdate_molly),
            label = stringResource(R.string.preferences__periodically_check_for_new_releases_and_ask_to_install_them),
            onCheckChanged = { onEvent(AppUpdatesSettingsEvent.AutoUpdateToggled(it)) },
            modifier = Modifier.testTag(AppUpdatesSettingsTestTags.ROW_AUTO_UPDATE)
          )
        }

        item {
          val lastChecked = rememberLastSuccessfulUpdateString(state.lastCheckedTime)
          Rows.TextRow(
            text = stringResource(R.string.EnableAppUpdatesMegaphone_check_for_updates),
            label = stringResource(
              R.string.AppUpdatesSettingsFragment__last_checked_s,
              lastChecked ?: stringResource(R.string.preferences__never)
            ),
            onClick = { onEvent(AppUpdatesSettingsEvent.CheckForUpdatesClicked) },
            modifier = Modifier.testTag(AppUpdatesSettingsTestTags.ROW_CHECK_FOR_UPDATES)
          )
        }
      }
    }
  }
}

@Composable
private fun rememberLastSuccessfulUpdateString(lastUpdateTime: Duration): String? {
  return remember(lastUpdateTime) {
    if (lastUpdateTime > Duration.ZERO) {
      val timestamp = lastUpdateTime.inWholeMilliseconds
      DateUtils.getRelativeTimeSpanString(timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    } else {
      null
    }
  }
}

@PreviewWrapper(SignalPreviewWrapper::class)
@DayNightPreviews
@Composable
private fun AppUpdatesSettingsScreenPreview() {
  AppUpdatesSettingsScreen(
    state = AppUpdatesSettingsState(
      lastCheckedTime = System.currentTimeMillis().milliseconds,
      autoUpdateEnabled = true,
      isAutoUpdateSupported = true,
      versionName = "8.40.2"
    ),
    onEvent = {}
  )
}

@PreviewWrapper(SignalPreviewWrapper::class)
@DayNightPreviews
@Composable
private fun AppUpdatesSettingsScreenNeverCheckedPreview() {
  AppUpdatesSettingsScreen(
    state = AppUpdatesSettingsState(versionName = "8.40.2"),
    onEvent = {}
  )
}

@PreviewWrapper(SignalPreviewWrapper::class)
@DayNightPreviews
@Composable
private fun AppUpdatesSettingsScreenStoreBuildPreview() {
  AppUpdatesSettingsScreen(
    state = AppUpdatesSettingsState(versionName = "8.40.2"),
    onEvent = {}
  )
}
