package com.nexus.control.system

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import android.os.BatteryManager as AndroidBatteryManager

data class BatteryState(
    val percent: Int? = null,
    val charging: Boolean = false,
    val full: Boolean = false,
    val powerSource: String? = null,
    val health: String? = null,
    val temperatureC: Float? = null,
    val powerSave: Boolean = false,
) {
    val statusText: String
        get() = when {
            full -> "Full"
            charging -> "Charging" + (powerSource?.let { " · $it" } ?: "")
            percent == null -> "Unknown"
            else -> "On battery"
        }
}

class BatteryManager(private val context: Context) {
    private val power = context.getSystemService(PowerManager::class.java)

    fun observe(): Flow<BatteryState> = combine(
        context.broadcasts(Intent.ACTION_BATTERY_CHANGED).map { parse(it) },
        context.broadcasts(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            .map { power.isPowerSaveMode }
            .onStart { emit(power.isPowerSaveMode) },
    ) { battery, saver -> battery.copy(powerSave = saver) }

    private fun parse(intent: Intent): BatteryState {
        fun extra(name: String) = intent.getIntExtra(name, -1)
        val status = extra(AndroidBatteryManager.EXTRA_STATUS)
        val temperature = intent.getIntExtra(AndroidBatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        return BatteryState(
            percent = Calculations.batteryPercent(
                extra(AndroidBatteryManager.EXTRA_LEVEL), extra(AndroidBatteryManager.EXTRA_SCALE),
            ),
            charging = status == AndroidBatteryManager.BATTERY_STATUS_CHARGING,
            full = status == AndroidBatteryManager.BATTERY_STATUS_FULL,
            powerSource = when (extra(AndroidBatteryManager.EXTRA_PLUGGED)) {
                AndroidBatteryManager.BATTERY_PLUGGED_AC -> "AC"
                AndroidBatteryManager.BATTERY_PLUGGED_USB -> "USB"
                AndroidBatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> null
            },
            health = when (extra(AndroidBatteryManager.EXTRA_HEALTH)) {
                AndroidBatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                AndroidBatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
                AndroidBatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                AndroidBatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
                AndroidBatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> null
            },
            temperatureC = if (temperature == Int.MIN_VALUE) null else temperature / 10f,
        )
    }
}
