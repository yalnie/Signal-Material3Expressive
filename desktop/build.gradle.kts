import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.jvm.toolchain.JvmVendorSpec

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.conveyor)
}

group = rootProject.extra["groupName"].toString()
version = rootProject.extra["versionName"].toString()

val javaVersionEnum: JavaVersion = rootProject.extra["javaVersionEnum"] as JavaVersion
val jvmTargetVersion = JvmTarget.fromTarget(javaVersionEnum.toString())
val appVersionName: String = rootProject.extra["versionName"].toString()
val appName: String = rootProject.extra["appName"].toString()
val packageId: String = rootProject.extra["packageName"].toString()

kotlin {
    // Conveyor packages the desktop app for Windows, macOS and Linux, so it needs a Java
    // toolchain vendor that offers builds for every target machine (same setup as Bifrost).
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersionEnum.toString().toInt()))
        vendor.set(JvmVendorSpec.MICROSOFT)
    }

    jvm {
        compilerOptions {
            jvmTarget.set(jvmTargetVersion)
        }
    }

    sourceSets {
        jvmMain.dependencies {
            implementation(project(":common"))
            // Compose 1.13 ships desktop binaries for all operating systems in these artifacts;
            // packaging strips the non-target ones (replaces deprecated desktop.currentOs).
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(jvmTargetVersion)
    }
}

tasks.withType<org.gradle.jvm.tasks.Jar>().configureEach {
    exclude("META-INF/*.RSA", "META-INF/*.DSA", "META-INF/*.SF")
}

compose.desktop {
    application {
        mainClass = "org.signal.expressive.desktop.MainKt"
        jvmArgs(
            "-Dsignal.version=$appVersionName",
            "-Dapple.awt.application.name=$appName"
        )

        buildTypes.release.proguard {
            isEnabled.set(false)
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = appName
            packageVersion = appVersionName
            description = "Signal Desktop with Material 3 Expressive"
            vendor = "Signal Messenger, LLC"

            modules(
                "java.desktop",
                "java.prefs",
                "java.logging",
                "jdk.crypto.ec",
                "jdk.unsupported"
            )

            windows {
                menu = true
                shortcut = true
                menuGroup = appName
                upgradeUuid = "0d5c8f0a-6a31-4d0e-9b40-2f7c9a1e8b31"
                iconFile.set(project.file("src/jvmMain/resources/icon.ico"))
            }

            macOS {
                bundleID = packageId
                iconFile.set(project.file("src/jvmMain/resources/icon.icns"))
            }

            linux {
                packageName = "signal-desktop"
                iconFile.set(project.file("src/jvmMain/resources/icon.png"))
            }
        }
    }
}

project.configurations.create("desktopRuntimeClasspath") {
    extendsFrom(project.configurations.findByName("jvmRuntimeClasspath")!!)
}

tasks.named<hydraulic.conveyor.gradle.WriteConveyorConfigTask>("writeConveyorConfig") {
    dependsOn(tasks.named("build"))

    doLast {
        val config = StringBuilder()
        config.appendLine("app.fsname = signal-desktop")
        config.appendLine("app.display-name = $appName")
        config.appendLine("app.rdns-name = $packageId")
        destination.get().asFile.appendText(config.toString())
    }
}

dependencies {
    linuxAarch64(libs.compose.linux.arm64)
    linuxAmd64(libs.compose.linux.x64)
    macAarch64(libs.compose.macos.arm64)
    macAmd64(libs.compose.macos.x64)
    windowsAarch64(libs.compose.windows.arm64)
    windowsAmd64(libs.compose.windows.x64)
}
