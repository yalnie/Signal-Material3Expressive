package org.signal.expressive.notifications

import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

actual object PlatformNotifications {
    actual val channelName: String = "Signal"
    actual val isSupported: Boolean = true

    private var permission: NotificationPermission = NotificationPermission.NotDetermined

    actual fun permission(): NotificationPermission = permission

    actual fun requestPermission(): NotificationPermission {
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(options) { granted, _ ->
            permission = if (granted) NotificationPermission.Granted else NotificationPermission.Denied
        }
        return permission
    }

    actual fun notify(notification: DesktopNotification) {
        val content = UNMutableNotificationContent()
        content.setTitle(notification.heading)
        content.setBody(notification.body)
        content.setSound(UNNotificationSound.defaultSound)
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.5, false)
        val request = UNNotificationRequest.requestWithIdentifier(notification.id, content, trigger)
        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request, null)
    }

    actual fun clearAll() {
        UNUserNotificationCenter.currentNotificationCenter().removeAllDeliveredNotifications()
    }
}
