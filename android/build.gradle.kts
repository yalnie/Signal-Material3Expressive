import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val compileSdkVersion: Int = rootProject.extra["compileSdk"] as Int
val targetSdkVersion: Int = rootProject.extra["targetSdk"] as Int
val minSdkVersion: Int = rootProject.extra["minSdk"] as Int
val appVersionCode: Int = rootProject.extra["versionCode"] as Int
val appVersionName: String = rootProject.extra["versionName"].toString()
val packageName: String = rootProject.extra["packageName"].toString()
val javaVersionEnum: JavaVersion = rootProject.extra["javaVersionEnum"] as JavaVersion

val keystoreFile = rootProject.file(System.getenv("KEYSTORE_PATH") ?: "signal-release-key.jks")
val keystorePassword = System.getenv("KEYSTORE_PASSWORD").orEmpty()

android {
    namespace = packageName
    compileSdk {
        version = release(compileSdkVersion) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = packageName
        minSdk = minSdkVersion
        targetSdk = targetSdkVersion
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        create("release") {
            if (keystoreFile.exists() && keystorePassword.isNotEmpty()) {
                storeFile = keystoreFile
                storePassword = keystorePassword
                keyAlias = System.getenv("KEYSTORE_ALIAS") ?: "signal"
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
        }
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfigs.findByName("release")?.takeIf { it.storeFile != null }?.let {
                signingConfig = it
            }
        }
    }

    compileOptions {
        sourceCompatibility = javaVersionEnum
        targetCompatibility = javaVersionEnum
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(javaVersionEnum.toString()))
        freeCompilerArgs.add("-Xjvm-default=all")
    }
}

dependencies {
    implementation(project(":common"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
