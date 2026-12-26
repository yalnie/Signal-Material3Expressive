plugins {
  id("signal-library")
}

android {
  namespace = "org.signal.apng"
}

dependencies {
  implementation(project(":core:util"))
}
