import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.multiplatform.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinx.serialization)
}

val compileSdkVersion: Int = rootProject.extra["compileSdk"] as Int
val minSdkVersion: Int = rootProject.extra["minSdk"] as Int
val javaVersionEnum: JavaVersion = JavaVersion.toVersion(libs.versions.javaVersion.get())
val jvmTargetVersion = JvmTarget.fromTarget(javaVersionEnum.toString())

kotlin {
    androidLibrary {
        namespace = "org.signal.expressive"
        compileSdk {
            version = release(compileSdkVersion) {
                minorApiLevel = 1
            }
        }
        minSdk = minSdkVersion
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true

        compilerOptions {
            jvmTarget.set(jvmTargetVersion)
        }
    }

    jvm {
        compilerOptions {
            jvmTarget.set(jvmTargetVersion)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SignalShared"
            isStatic = true
        }
    }

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexpect-actual-classes",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=androidx.compose.animation.ExperimentalAnimationApi",
            "-opt-in=kotlin.time.ExperimentalTime"
        )
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.animation)
            api(libs.compose.ui)
            api(libs.compose.material3)
            api(libs.compose.components.resources)

            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }

        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "org.signal.expressive.resources"
    generateResClass = always
}
