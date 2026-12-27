@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.hq.hydraulic.software")
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.hq.hydraulic.software")
    }
}

rootProject.name = "Signal"

// Kotlin Multiplatform layout (same as nwc-app / Bifrost):
//   common/  -> shared Compose Multiplatform UI + domain (Android, JVM/Desktop, iOS)
//   android/ -> thin Android app hosting :common (mipmap-only res)
//   desktop/ -> Compose Desktop app with Conveyor packaging
//   iosApp/  -> Xcode project embedding the :common "SignalShared" framework
include(":android")
include(":common")
include(":desktop")
