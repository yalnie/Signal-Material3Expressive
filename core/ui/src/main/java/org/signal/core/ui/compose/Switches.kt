/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.core.ui.compose

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

object Switches {

  @Composable
  fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors()
  ) {
    androidx.compose.material3.Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = modifier,
      enabled = enabled,
      thumbContent = {
        Icon(
          imageVector = if (checked) SignalIcons.Check.imageVector else SignalIcons.X.imageVector,
          contentDescription = null,
          modifier = Modifier.size(SwitchDefaults.IconSize)
        )
      },
      colors = colors
    )
  }
}
