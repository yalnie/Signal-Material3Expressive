package org.signal.expressive.notifications

actual object PlatformNotifications {
    actual val channelName: String = "Signal"
    actual val isSupported: Boolean = true

    private var permission: NotificationPermission = NotificationPermission.Granted

    actual fun permission(): NotificationPermission = permission

    actual fun requestPermission(): NotificationPermission {
        permission = NotificationPermission.Granted
        return permission
    }

    actual fun notify(notification: DesktopNotification) {
        // Signal Android delivers notifications through its own NotificationChannels; when the
        // shared hub is embedded the host app is responsible for posting the notification.
    }

    actual fun clearAll() = Unit
}
