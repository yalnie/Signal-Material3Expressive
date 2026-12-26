package org.signal.expressive

import java.util.prefs.Preferences

actual object Platform : PlatformInfo {
    private val osName: String = System.getProperty("os.name").orEmpty()

    override val name: String = when {
        osName.contains("Mac", ignoreCase = true) -> "macOS"
        osName.contains("Win", ignoreCase = true) -> "Windows"
        osName.contains("Linux", ignoreCase = true) -> "Linux"
        else -> osName.ifBlank { "Desktop" }
    }

    override val isAndroid: Boolean = false
    override val isDesktop: Boolean = true
    override val isIos: Boolean = false
    override val appVersion: String = System.getProperty("signal.version") ?: SIGNAL_VERSION
}

actual object PlatformSettings {
    private val prefs: Preferences? = runCatching {
        Preferences.userRoot().node("org/signal/expressive")
    }.getOrNull()

    private val fallback = mutableMapOf<String, String>()

    actual fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        getString(key)?.toBooleanStrictOrNull() ?: defaultValue

    actual fun putBoolean(key: String, value: Boolean) = putString(key, value.toString())

    actual fun getString(key: String): String? {
        val stored = prefs?.let { runCatching { it.get(key, null) }.getOrNull() }
        return stored ?: fallback[key]
    }

    actual fun putString(key: String, value: String) {
        fallback[key] = value
        prefs?.let {
            runCatching {
                it.put(key, value)
                it.flush()
            }
        }
    }
}
