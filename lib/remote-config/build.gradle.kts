plugins {
  id("signal-library")
  id("kotlin-parcelize")
}

android {
  namespace = "org.signal.remoteconfig"

}

dependencies {
  api(project(":lib:network"))
  api(project(":lib:storage"))
  implementation(project(":core:util-jvm"))
  implementation(project(":core:serialization"))

}
