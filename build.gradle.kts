// Shared project metadata (same pattern as nwc-app / Bifrost).
extra["versionCode"] = 180000
extra["versionName"] = "8.40.2"

extra["compileSdk"] = 37
extra["targetSdk"] = 36
extra["minSdk"] = 24

extra["javaVersionEnum"] = JavaVersion.VERSION_21

extra["groupName"] = "org.thoughtcrime.securesms"
extra["packageName"] = "org.thoughtcrime.securesms"
extra["appName"] = "Signal"

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.multiplatform.android.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlinx.serialization) apply false
    alias(libs.plugins.conveyor) apply false
}

group = extra["groupName"].toString()
version = extra["versionName"].toString()
