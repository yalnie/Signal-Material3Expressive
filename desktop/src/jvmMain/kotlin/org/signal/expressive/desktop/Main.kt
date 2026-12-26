package org.signal.expressive.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.skia.Image
import org.signal.expressive.SignalExpressiveApp
import java.awt.Dimension

fun main() {
    System.setProperty("apple.laf.useScreenMenuBar", "true")
    System.setProperty("apple.awt.application.appearance", "system")
    System.setProperty("apple.awt.application.name", "Signal")

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 840.dp)
        val windowIcon = remember {
            Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")
                ?.use { it.readBytes() }
                ?.let { Image.makeFromEncoded(it).toComposeImageBitmap() }
                ?.let { BitmapPainter(it) }
        }

        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "Signal",
            icon = windowIcon
        ) {
            window.minimumSize = Dimension(420, 640)
            SignalExpressiveApp()
        }
    }
}
