plugins {
  id("signal-library")
  id("kotlin-parcelize")
  alias(libs.plugins.ktlint)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlinx.serialization)
}

ktlint {
  version.set("1.5.0")
}

android {
  namespace = "org.signal.mediasend"

  buildFeatures {
    compose = true
  }

}

dependencies {
  lintChecks(project(":lintchecks"))
  ktlintRuleset(libs.ktlint.twitter.compose)

  // Project dependencies
  implementation(project(":core:ui"))
  implementation(project(":core:util"))
  implementation(project(":lib:image-editor"))
  implementation(project(":lib:glide"))
  implementation(project(":lib:video"))
  implementation(project(":lib:remote-config"))
  implementation(project(":feature:camera"))

  // Compose BOM
  platform(libs.androidx.compose.bom).let { composeBom ->
    implementation(composeBom)
  }

  // Compose dependencies
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.fragment.compose)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui.tooling.preview)
  debugImplementation(libs.androidx.compose.ui.tooling.core)

  // Navigation 3
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)

  // Paging
  implementation(libs.androidx.paging.compose)

  // Kotlinx Serialization
  implementation(libs.kotlinx.serialization.json)

  // Lifecycle
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Permissions
  implementation(libs.accompanist.permissions)

  // Media
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)

  // CameraX
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.compose)

  // Testing
}
