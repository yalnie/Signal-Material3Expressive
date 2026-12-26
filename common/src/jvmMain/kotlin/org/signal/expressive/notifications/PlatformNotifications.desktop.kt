package org.signal.expressive.notifications

import java.awt.Color
import java.awt.Image
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Desktop notification implementation.
 *
 * On Windows this shows a native toast through WinRT (`ToastNotificationManager`) using the same
 * `ToastText02` template and `Notification.IM` sound as Signal Desktop. macOS and Linux use the
 * AWT tray notification (which maps to the system notification center on macOS).
 */
actual object PlatformNotifications {
    private val osName: String = System.getProperty("os.name").orEmpty()
    private val isWindows: Boolean = osName.contains("Win", ignoreCase = true)
    private var trayIcon: TrayIcon? = null
    private var permission: NotificationPermission = NotificationPermission.NotDetermined

    actual val channelName: String = "Signal notifications"
    actual val isSupported: Boolean get() = isWindows || SystemTray.isSupported()

    actual fun permission(): NotificationPermission = permission

    actual fun requestPermission(): NotificationPermission {
        permission = if (isSupported) NotificationPermission.Granted else NotificationPermission.Denied
        return permission
    }

    actual fun notify(notification: DesktopNotification) {
        if (!isSupported) return
        if (permission == NotificationPermission.NotDetermined) {
            requestPermission()
        }
        if (isWindows && showWindowsToast(notification)) {
            return
        }
        showTrayMessage(notification)
    }

    actual fun clearAll() {
        trayIcon?.let { icon ->
            runCatching { SystemTray.getSystemTray().remove(icon) }
        }
        trayIcon = null
    }

    private fun showWindowsToast(notification: DesktopNotification): Boolean {
        return runCatching {
            val xml = WindowsToastRenderer.renderToastXml(
                heading = notification.heading,
                body = notification.body
            )
            val process = ProcessBuilder(WindowsToastRenderer.buildShowCommand(xml))
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(6, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                false
            } else {
                process.exitValue() == 0
            }
        }.getOrDefault(false)
    }

    private fun showTrayMessage(notification: DesktopNotification) {
        runCatching {
            val icon = ensureTrayIcon() ?: return
            icon.displayMessage(notification.heading, notification.body, TrayIcon.MessageType.INFO)
        }
    }

    @Synchronized
    private fun ensureTrayIcon(): TrayIcon? {
        trayIcon?.let { return it }
        if (!SystemTray.isSupported()) return null
        val image: Image = loadIcon() ?: createFallbackIcon()
        val icon = TrayIcon(image, "Signal").apply { isImageAutoSize = true }
        return runCatching {
            SystemTray.getSystemTray().add(icon)
            trayIcon = icon
            icon
        }.getOrNull()
    }

    private fun loadIcon(): Image? = runCatching {
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")
            ?: return null
        stream.use { ImageIO.read(it) }
    }.getOrNull()

    private fun createFallbackIcon(): Image {
        val image = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB)
        val graphics = image.createGraphics()
        graphics.color = Color(0x2C, 0x58, 0xC3)
        graphics.fillOval(0, 0, 64, 64)
        graphics.dispose()
        return image
    }
}
