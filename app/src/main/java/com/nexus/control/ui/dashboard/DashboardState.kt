package com.nexus.control.ui.dashboard

import com.nexus.control.data.UserSettings
import com.nexus.control.media.MediaCommand
import com.nexus.control.media.MediaState
import com.nexus.control.system.BatteryState
import com.nexus.control.system.BrightnessState
import com.nexus.control.system.NetworkState
import com.nexus.control.system.PermissionState
import com.nexus.control.system.SystemScreen
import com.nexus.control.system.TorchState
import com.nexus.control.system.VolumeState
import com.nexus.control.system.VolumeStream

/** Order matches the dashboard's list items, so ordinal is the scroll index. */
enum class Destination { TOP, CONNECTIVITY, DISPLAY, SOUND, BATTERY, MEDIA, QUICK_ACTIONS }

/** A null section means "still loading". */
data class DashboardState(
    val time: String = "",
    val date: String = "",
    val network: NetworkState? = null,
    val brightness: BrightnessState? = null,
    val volume: VolumeState? = null,
    val battery: BatteryState? = null,
    val media: MediaState? = null,
    val torch: TorchState = TorchState(),
    val permissions: PermissionState = PermissionState(),
    val settings: UserSettings = UserSettings(),
)

interface DashboardActions {
    fun openScreen(screen: SystemScreen) {}
    fun setBrightness(fraction: Float) {}
    fun requestWriteSettings() {}
    fun setVolume(stream: VolumeStream, fraction: Float) {}
    fun toggleMute(stream: VolumeStream) {}
    fun mediaCommand(command: MediaCommand) {}
    fun requestNotificationAccess() {}
    fun requestBluetooth() {}
    fun toggleTorch() {}
    fun openSettings() {}
}
