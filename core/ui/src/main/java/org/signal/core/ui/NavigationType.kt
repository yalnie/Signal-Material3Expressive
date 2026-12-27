/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.core.ui

import androidx.compose.runtime.Composable

/**
 * Where a window's top-level navigation is placed: along the start edge, or across the bottom.
 */
enum class NavigationType {
  RAIL,
  BAR,
  BAR_HORIZONTAL;

  val isRail: Boolean
    get() = this == RAIL

  val isBottomBar: Boolean
    get() = this != RAIL

  companion object {
    @Composable
    fun rememberNavigationType(): NavigationType = rememberWindowBreakpoint().navigationType
  }
}

val WindowBreakpoint.navigationType: NavigationType
  get() = when (this) {
    is WindowBreakpoint.Small -> NavigationType.BAR
    is WindowBreakpoint.Medium -> NavigationType.BAR_HORIZONTAL
    is WindowBreakpoint.Large -> NavigationType.RAIL
  }
