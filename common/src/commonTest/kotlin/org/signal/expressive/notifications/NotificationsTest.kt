package org.signal.expressive.notifications

import org.signal.expressive.data.SignalRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationsTest {
    @Test
    fun escapesXmlSpecialCharacters() {
        assertEquals("Tom &amp; Jerry &lt;3 &quot;hi&quot; &apos;there&apos;", WindowsToastRenderer.escapeXml("Tom & Jerry <3 \"hi\" 'there'"))
    }

    @Test
    fun rendersDesktopCompatibleWindowsToast() {
        val xml = WindowsToastRenderer.renderToastXml(
            heading = "Alice",
            body = "Dinner <tonight> & dessert?",
            launch = "signale://conversation/alice"
        )
        assertTrue(xml.startsWith("<toast launch=\"signale://conversation/alice\" activationType=\"protocol\">"))
        assertTrue(xml.contains("<binding template=\"ToastText02\">"))
        assertTrue(xml.contains("<text id=\"1\">Alice</text>"))
        assertTrue(xml.contains("<text id=\"2\">Dinner &lt;tonight&gt; &amp; dessert?</text>"))
        assertTrue(xml.contains("<audio src=\"ms-winsoundevent:Notification.IM\" silent=\"false\"/>"))
    }

    @Test
    fun toastWithoutLaunchOrSoundOmitsOptionalParts() {
        val xml = WindowsToastRenderer.renderToastXml("Alice", "Hello", launch = null, playMessageSound = false)
        assertTrue(xml.startsWith("<toast><visual>"))
        assertTrue(!xml.contains("<audio"))
        assertTrue(!xml.contains("activationType"))
    }

    @Test
    fun buildsEncodedPowerShellShowCommand() {
        val command = WindowsToastRenderer.buildShowCommand("<toast/>")
        assertEquals(listOf("powershell", "-NoProfile", "-NonInteractive", "-EncodedCommand"), command.dropLast(1))
        assertTrue(command.last().isNotBlank())

        val decoded = decodeUtf16Base64(WindowsToastRenderer.utf16Base64("Show-Toast"))
        assertEquals("Show-Toast", decoded)
        assertEquals("Zg==", WindowsToastRenderer.base64("f".encodeToByteArray()))
        assertEquals("Zm9v", WindowsToastRenderer.base64("foo".encodeToByteArray()))
    }

    @Test
    fun incomingMessageSimulationMarksChatUnread() {
        val repository = SignalRepository()
        val before = repository.conversation("alice")!!
        val message = repository.simulateIncomingMessage("alice", "Ping!", nowMillis = 5_000L)
        assertNotNull(message)
        val after = repository.conversation("alice")!!
        assertEquals(before.messages.size + 1, after.messages.size)
        assertEquals(before.unreadCount + 1, after.unreadCount)
        assertTrue(after.isUnread)
        assertEquals(5_000L, after.lastActivity)
        assertEquals("alice", message.senderId)
        assertEquals(message, after.lastMessage)

        assertNull(repository.simulateIncomingMessage("missing", "hello"))
        assertNull(repository.simulateIncomingMessage("alice", "   "))
    }

    @Test
    fun incomingGroupMessageUsesMemberAsSender() {
        val repository = SignalRepository()
        val message = repository.simulateIncomingMessage("weekend-hikers", "Trail moved to Sunday")
        assertNotNull(message)
        assertEquals("priya", message.senderId)
        assertEquals("Priya: Trail moved to Sunday", repository.conversation("weekend-hikers")!!.subtitle)
    }

    @Test
    fun markAllReadClearsUnreadCounts() {
        val repository = SignalRepository()
        repository.markAllRead()
        assertTrue(repository.conversations.value.all { !it.isUnread && it.unreadCount == 0 })
    }

    private fun decodeUtf16Base64(encoded: String): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val bytes = mutableListOf<Int>()
        var buffer = 0
        var bits = 0
        for (c in encoded) {
            if (c == '=') break
            val value = alphabet.indexOf(c)
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                bytes += (buffer shr bits) and 0xFF
            }
        }
        val chars = StringBuilder()
        var i = 0
        while (i + 1 < bytes.size) {
            chars.append(((bytes[i + 1] shl 8) or bytes[i]).toChar())
            i += 2
        }
        return chars.toString()
    }
}
