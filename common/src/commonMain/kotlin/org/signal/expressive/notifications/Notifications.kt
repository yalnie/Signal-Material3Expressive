package org.signal.expressive.notifications

/** A notification about a new message, mirroring Signal Desktop's `WindowsNotificationData`. */
data class DesktopNotification(
    val id: String,
    val conversationId: String,
    val heading: String,
    val body: String,
    val sentAtMillis: Long
)

enum class NotificationPermission { NotDetermined, Granted, Denied }

/**
 * Cross-platform notification sink.
 *
 * * Desktop (JVM): uses the AWT tray for macOS/Linux and native Windows toast notifications
 *   (WinRT `ToastNotificationManager` with Signal Desktop's `ToastText02` template) on Windows.
 * * Android: the host Signal app owns the notification channel; the shared hub only reports
 *   support so the UI can show the right state.
 * * iOS: posts `UNUserNotificationCenter` local notifications.
 */
expect object PlatformNotifications {
    val channelName: String
    val isSupported: Boolean
    fun permission(): NotificationPermission
    fun requestPermission(): NotificationPermission
    fun notify(notification: DesktopNotification)
    fun clearAll()
}

/**
 * Renders the toast XML Signal Desktop sends on Windows
 * (`reference/Signal-Desktop/app/renderWindowsToast.std.tsx`).
 *
 * Uses `ToastText02` (bold heading + body) with Signal's `Notification.IM` sound so incoming
 * message toasts look and sound like the desktop client.
 */
object WindowsToastRenderer {
    /** Windows PowerShell's AppUserModelID, usable by unpackaged Win32 apps for toasts. */
    const val POWERSHELL_APP_ID: String = "{1AC14E77-02E7-4E5D-B744-2EB1AE5198B7}\\WindowsPowerShell\\v1.0\\powershell.exe"

    fun escapeXml(value: String): String = buildString(value.length) {
        for (char in value) {
            when (char) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (char.code >= 0x20 || char == '\n' || char == '\t') append(char)
            }
        }
    }

    fun renderToastXml(
        heading: String,
        body: String,
        launch: String? = null,
        playMessageSound: Boolean = true
    ): String {
        val launchAttribute = if (launch != null) {
            " launch=\"${escapeXml(launch)}\" activationType=\"protocol\""
        } else {
            ""
        }
        val audio = if (playMessageSound) {
            "<audio src=\"ms-winsoundevent:Notification.IM\" silent=\"false\"/>"
        } else {
            ""
        }
        return "<toast$launchAttribute>" +
            "<visual><binding template=\"ToastText02\">" +
            "<text id=\"1\">${escapeXml(heading)}</text>" +
            "<text id=\"2\">${escapeXml(body)}</text>" +
            "</binding></visual>" +
            audio +
            "</toast>"
    }

    /**
     * Builds the PowerShell command line that shows the toast via WinRT. The toast XML is passed
     * as base64 (UTF-8) so no quoting issues can occur.
     */
    fun buildShowCommand(xml: String, appId: String = POWERSHELL_APP_ID): List<String> {
        val encodedXml = base64(xml.encodeToByteArray())
        val script = """
            [Windows.UI.Notifications.ToastNotificationManager, Windows.UI.Notifications, ContentType = WindowsRuntime] > ${'$'}null
            [Windows.Data.Xml.Dom.XmlDocument, Windows.Data.Xml.Dom.XmlDocument, ContentType = WindowsRuntime] > ${'$'}null
            ${'$'}xml = New-Object Windows.Data.Xml.Dom.XmlDocument
            ${'$'}xml.LoadXml([System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String('$encodedXml')))
            ${'$'}toast = New-Object Windows.UI.Notifications.ToastNotification ${'$'}xml
            [Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier('${appId.replace("'", "''")}').Show(${'$'}toast)
        """.trimIndent()
        return listOf("powershell", "-NoProfile", "-NonInteractive", "-EncodedCommand", utf16Base64(script))
    }

    internal fun base64(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val output = StringBuilder((bytes.size + 2) / 3 * 4)
        var index = 0
        while (index < bytes.size) {
            val b0 = bytes[index++].toInt() and 0xFF
            val hasB1 = index < bytes.size
            val b1 = if (hasB1) bytes[index++].toInt() and 0xFF else 0
            val hasB2 = index < bytes.size
            val b2 = if (hasB2) bytes[index++].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            output.append(alphabet[(triple shr 18) and 0x3F])
            output.append(alphabet[(triple shr 12) and 0x3F])
            output.append(if (hasB1) alphabet[(triple shr 6) and 0x3F] else '=')
            output.append(if (hasB2) alphabet[triple and 0x3F] else '=')
        }
        return output.toString()
    }

    internal fun utf16Base64(text: String): String {
        val bytes = ByteArray(text.length * 2)
        text.forEachIndexed { i, c ->
            bytes[i * 2] = (c.code and 0xFF).toByte()
            bytes[i * 2 + 1] = ((c.code shr 8) and 0xFF).toByte()
        }
        return base64(bytes)
    }
}
