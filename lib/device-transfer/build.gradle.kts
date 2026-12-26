plugins {
  id("signal-library")
}

android {
  namespace = "org.signal.devicetransfer"
}

dependencies {
  implementation(project(":core:util"))
  implementation(libs.libsignal.android)

}
