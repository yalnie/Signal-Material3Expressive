val localProps = java.util.Properties().also { props ->
  val localPropsFile = file("local.properties")
  if (localPropsFile.exists()) {
    localPropsFile.inputStream().use { props.load(it) }
  }
}

fun optionalBuildCacheValue(envKey: String, localKey: String): String? {
  return System.getenv(envKey)?.takeIf { it.isNotBlank() }
    ?: localProps.getProperty(localKey)?.takeIf { it.isNotBlank() }
}

val remoteBuildCacheUrl: String? = optionalBuildCacheValue("SIGNAL_BUILD_CACHE_URL", "signal.build.cache.url")
val remoteBuildCacheUser: String? = optionalBuildCacheValue("SIGNAL_BUILD_CACHE_USER", "signal.build.cache.user")
val remoteBuildCachePassword: String? = optionalBuildCacheValue("SIGNAL_BUILD_CACHE_PASSWORD", "signal.build.cache.password")

buildCache {
  if (remoteBuildCacheUrl != null) {
    remote<HttpBuildCache> {
      url = uri(remoteBuildCacheUrl)
      isPush = System.getenv("SIGNAL_BUILD_CACHE_PUSH") == "true"
      if (remoteBuildCacheUser != null && remoteBuildCachePassword != null) {
        credentials {
          username = remoteBuildCacheUser
          password = remoteBuildCachePassword
        }
      }
    }
  }
}

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
    maven("https://maven.hq.hydraulic.software")
  }
  includeBuild("build-logic")
}
dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    mavenLocal()
    maven("https://maven.hq.hydraulic.software")
    maven {
      // Vendored copy of org.signal:aesgcmprovider (also published on Signal's GitHub raw maven
      // repo, which is rate limited on shared CI runners).
      url = uri(rootDir.resolve("third_party/maven"))
      content {
        includeGroup("org.signal")
        includeModule("org.signal", "aesgcmprovider")
      }
    }
    maven {
      url = uri("https://raw.githubusercontent.com/signalapp/maven/master/sqlcipher/release/")
      content {
        includeGroup("org.signal")
        includeModule("org.signal", "sqlcipher-android")
      }
    }
    maven {
      // Fallback for aesgcmprovider; other org.signal artifacts live on build-artifacts below.
      url = uri("https://raw.githubusercontent.com/signalapp/maven/master/aesgcmprovider/release/")
      content {
        includeGroup("org.signal")
        includeModule("org.signal", "aesgcmprovider")
      }
    }
    maven {
      url = uri("https://dl.cloudsmith.io/qxAgwaeEE1vN8aLU/mobilecoin/mobilecoin/maven/")
    }
    maven {
      name = "SignalBuildArtifacts"
      url = uri("https://build-artifacts.signal.org/libraries/maven/")
      content {
        includeGroupByRegex("org\\.signal.*")
      }
    }
  }
  versionCatalogs {
    // libs.versions.toml is automatically registered.
    create("lintLibs") {
      from(files("gradle/lint-libs.versions.toml"))
    }
  }
}

// To build libsignal from source, set the libsignalClientPath property in gradle.properties.
val libsignalClientPath = if (extra.has("libsignalClientPath")) extra.get("libsignalClientPath") else null
if (libsignalClientPath is String) {
  includeBuild(rootDir.resolve(libsignalClientPath + "/java")) {
    name = "libsignal-client"
    dependencySubstitution {
      substitute(module("org.signal:libsignal-client")).using(project(":client"))
      substitute(module("org.signal:libsignal-android")).using(project(":android"))
    }
  }
}

// Android app (the full Signal Android implementation, consuming the shared KMP module)
include(":android")

// Kotlin Multiplatform (same layout as nwc-app / Bifrost):
//   common/  -> shared Compose Multiplatform UI + domain (Android, JVM/Desktop, iOS)
//   desktop/ -> Compose Desktop application
//   iosApp/  -> Xcode project embedding the :common framework
include(":common")
include(":desktop")

// Core modules
include(":core:util")
include(":core:util-jvm")
include(":core:network")
include(":core:ui")
include(":core:serialization")
include(":core:database")

// Lib modules
include(":lib:libsignal-service")
include(":lib:network")
include(":lib:glide")
include(":lib:photoview")
include(":lib:sticky-header-grid")
include(":lib:paging")
include(":lib:device-transfer")
include(":lib:donations")
include(":lib:contacts")
include(":lib:qr")
include(":lib:spinner")
include(":lib:video")
include(":lib:image-editor")
include(":lib:debuglogs-viewer")
include(":lib:blurhash")
include(":lib:apng")
include(":lib:emoji")
include(":lib:archive")
include(":lib:ui-components")
include(":lib:signal-login")
include(":lib:password-manager")
include(":lib:storage")
include(":lib:remote-config")
include(":lib:locale")

// Feature modules
include(":feature:app-settings")
include(":feature:registration")
include(":feature:camera")
include(":feature:media-send")
include(":feature:chat-settings")
include(":feature:media-keyboard")
include(":feature:media-viewer")
include(":feature:media-overview")
include(":feature:contact-management")

// Lint checks module
include(":lintchecks")

rootProject.name = "Signal"
