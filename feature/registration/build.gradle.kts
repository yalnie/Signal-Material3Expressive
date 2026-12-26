plugins {
  id("signal-library")
  id("kotlin-parcelize")
  id("com.squareup.wire")
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlinx.serialization)
}

android {
  namespace = "org.signal.registration"

  buildFeatures {
    compose = true
    buildConfig = true
  }

  lint {
    disable += "StopShip"
  }

}

wire {
  kotlin {
    javaInterop = true
  }

  sourcePath {
    srcDir("src/main/protowire")
  }
}

dependencies {
  lintChecks(project(":lintchecks"))

  // Project dependencies
  api(project(":lib:archive"))
  api(project(":lib:network"))
  implementation(project(":core:ui"))
  implementation(project(":core:util"))
  implementation(project(":core:serialization"))
  implementation(project(":lib:device-transfer"))
  implementation(project(":lib:locale"))
  implementation(project(":lib:password-manager"))
  implementation(project(":lib:signal-login"))
  implementation(project(":lib:ui-components"))
  implementation(libs.libsignal.android)

  // Compose BOM
  platform(libs.androidx.compose.bom).let { composeBom ->
    implementation(composeBom)
  }

  // Compose dependencies
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui.tooling.preview)
  debugImplementation(libs.androidx.compose.ui.tooling.core)

  // Navigation 3
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)

  // Kotlinx Serialization
  implementation(libs.kotlinx.serialization.json)

  // Lifecycle
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Permissions
  implementation(libs.accompanist.permissions)

  // Phone number formatting
  implementation(libs.google.libphonenumber)

  // Phone number hint + SMS verification code retriever
  implementation(libs.google.play.services.auth)
  implementation(libs.kotlinx.coroutines.play.services)

  // Testing
}
