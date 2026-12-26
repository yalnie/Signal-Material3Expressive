/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

plugins {
  id("signal-library")
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "org.signal.mediakeyboard"

  buildFeatures {
    compose = true
  }

}

dependencies {
  lintChecks(project(":lintchecks"))

  // Signal Core
  implementation(project(":core:util"))
  implementation(project(":core:ui"))
  implementation(project(":lib:glide"))
  implementation(project(":lib:video"))
  implementation(project(":lib:remote-config"))

  // Compose BOM
  platform(libs.androidx.compose.bom).let { composeBom ->
    implementation(composeBom)
  }

  // Compose dependencies
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material.icons.extended)
  debugImplementation(libs.androidx.compose.ui.tooling.core)

  // Core AndroidX
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)

  // Lifecycle
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Media3 for gif (mp4) playback
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui.compose)

  // Rendering custom emoji drawables
  implementation(libs.accompanist.drawablepainter)

  // Testing
}
