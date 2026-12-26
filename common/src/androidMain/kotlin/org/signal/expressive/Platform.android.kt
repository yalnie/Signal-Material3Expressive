package org.signal.expressive

actual object Platform : PlatformInfo {
    override val name: String = "Android"
    override val isAndroid: Boolean = true
    override val isDesktop: Boolean = false
    override val isIos: Boolean = false
    override val appVersion: String = SIGNAL_VERSION
}

/**
 * In-memory settings for the Android KMP target. When the shared UI is embedded in the
 * Signal Android app the host can mirror these values into SignalStore if persistence is
 * desired; the standalone `ExpressiveHubActivity` keeps them for the lifetime of the process.
 */
actual object PlatformSettings {
    private val values = mutableMapOf<String, String>()

    actual fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        values[key]?.toBooleanStrictOrNull() ?: defaultValue

    actual fun putBoolean(key: String, value: Boolean) {
        values[key] = value.toString()
    }

    actual fun getString(key: String): String? = values[key]

    actual fun putString(key: String, value: String) {
        values[key] = value
    }
}
