plugins {
  id("signal-library")
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "org.signal.uicomponents"

  buildFeatures {
    compose = true
  }

}

dependencies {
  lintChecks(project(":lintchecks"))

  api(project(":core:ui"))

  implementation(project(":core:util"))
  implementation(project(":lib:emoji"))
  implementation(project(":lib:glide"))
  implementation(project(":lib:photoview"))

  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.exifinterface)
  implementation(libs.subsampling.scale.image.view)

  // Testing

  // Supplies the ComponentActivity that createComposeRule() launches the screen into
}
