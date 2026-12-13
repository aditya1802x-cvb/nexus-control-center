package com.nexus.control

import android.app.Application
import android.content.Context
import com.nexus.control.data.BatteryRepository
import com.nexus.control.data.SettingsRepository
import com.nexus.control.media.MediaRepository
import com.nexus.control.system.BatteryManager
import com.nexus.control.system.BrightnessManager
import com.nexus.control.system.NetworkManager
import com.nexus.control.system.PermissionManager
import com.nexus.control.system.TorchManager
import com.nexus.control.system.VolumeManager

/** Small hand-written dependency container shared by the activity and the tiles. */
class AppContainer(context: Context) {
    val permissions = PermissionManager(context)
    val torch = TorchManager(context)
    val brightness = BrightnessManager(context)
    val volume = VolumeManager(context)
    val network = NetworkManager(context)
    val battery = BatteryRepository(BatteryManager(context))
    val media = MediaRepository(context, permissions)
    val settings = SettingsRepository(context)
}

class NexusApplication : Application() {
    val container by lazy { AppContainer(applicationContext) }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as NexusApplication).container
