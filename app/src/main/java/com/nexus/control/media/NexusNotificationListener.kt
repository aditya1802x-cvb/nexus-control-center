package com.nexus.control.media

import android.service.notification.NotificationListenerService

/**
 * Exists only so Android lets the app read active media sessions.
 * It deliberately overrides nothing: notification content is never read or stored.
 */
class NexusNotificationListener : NotificationListenerService()
