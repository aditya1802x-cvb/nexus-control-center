package com.nexus.control.system

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.nexus.control.media.NexusNotificationListener

data class PermissionState(
    val writeSettings: Boolean = false,
    val notificationAccess: Boolean = false,
    val bluetoothConnect: Boolean = false,
)

class PermissionManager(private val context: Context) {
    val listenerComponent = ComponentName(context, NexusNotificationListener::class.java)

    fun hasWriteSettings(): Boolean = Settings.System.canWrite(context)

    fun hasNotificationAccess(): Boolean =
        context.getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(listenerComponent)

    fun hasBluetoothConnect(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    fun snapshot() = PermissionState(
        writeSettings = hasWriteSettings(),
        notificationAccess = hasNotificationAccess(),
        bluetoothConnect = hasBluetoothConnect(),
    )
}
