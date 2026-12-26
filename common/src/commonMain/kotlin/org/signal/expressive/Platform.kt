package org.signal.expressive

/** Version of the Signal client this shared module ships with. */
const val SIGNAL_VERSION: String = "8.40.2"

/** Version of Material 3 Expressive design system this module targets. */
const val MATERIAL3_EXPRESSIVE_VERSION: String = "1.5.0"

/** Information about the host that is running the shared Compose UI. */
interface PlatformInfo {
    /** Human readable platform name, e.g. `Android`, `macOS`, `Windows`, `iOS`. */
    val name: String
    val isAndroid: Boolean
    val isDesktop: Boolean
    val isIos: Boolean
    val appVersion: String
}

expect object Platform : PlatformInfo

/**
 * Tiny multiplatform key/value store backing user preferences (theme, accent color,
 * notification toggles, ...). Backed by SharedPreferences-compatible storage per platform:
 * `java.util.prefs` on desktop, `NSUserDefaults` on iOS and an in-memory map on Android
 * (where the host app owns persistent storage).
 */
expect object PlatformSettings {
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}
