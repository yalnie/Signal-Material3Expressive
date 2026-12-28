plugins {
  id("signal-library")
}

android {
  namespace = "info.guardianproject.netcipher"
}

dependencies {
  implementation(project(":core:util"))
  implementation(libs.androidx.core.ktx)
  lintChecks(project(":lintchecks"))
}
