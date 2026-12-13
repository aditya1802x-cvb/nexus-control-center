package com.nexus.control.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Official settings screens, each with a general fallback. */
enum class SystemScreen(private val action: String, private val forThisApp: Boolean = false) {
    WIFI(Settings.ACTION_WIFI_SETTINGS),
    BLUETOOTH(Settings.ACTION_BLUETOOTH_SETTINGS),
    MOBILE_NETWORK(Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
    AIRPLANE(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
    DISPLAY(Settings.ACTION_DISPLAY_SETTINGS),
    SOUND(Settings.ACTION_SOUND_SETTINGS),
    BATTERY_SAVER(Settings.ACTION_BATTERY_SAVER_SETTINGS),
    WRITE_SETTINGS(Settings.ACTION_MANAGE_WRITE_SETTINGS, forThisApp = true),
    NOTIFICATION_ACCESS(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
    APP_DETAILS(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, forThisApp = true);

    /** Intents to try in order. */
    fun intents(context: Context): List<Intent> {
        val primary = Intent(action)
        if (forThisApp) primary.data = Uri.fromParts("package", context.packageName, null)
        return listOf(primary, Intent(Settings.ACTION_SETTINGS))
            .map { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    }

    fun open(context: Context): Boolean = intents(context).any {
        try {
            context.startActivity(it)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }
}
