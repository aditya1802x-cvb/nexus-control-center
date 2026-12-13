package com.nexus.control.ui.dashboard

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.control.R
import com.nexus.control.system.RadioState
import com.nexus.control.system.SystemScreen
import com.nexus.control.system.VolumeStream
import com.nexus.control.ui.components.CircleButton
import com.nexus.control.ui.components.LinkRow
import com.nexus.control.ui.components.LoadingBar
import com.nexus.control.ui.components.NexusCard
import com.nexus.control.ui.components.NexusSlider
import com.nexus.control.ui.components.QuickAction
import com.nexus.control.ui.components.SectionTitle
import com.nexus.control.ui.components.ShortcutTile
import com.nexus.control.ui.theme.NexusColors
import kotlin.math.roundToInt

@Composable
fun Header(state: DashboardState, actions: DashboardActions) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("NEXUS", fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 8.sp,
                modifier = Modifier.weight(1f))
            Text(state.battery?.percent?.let { "$it%" } ?: "--%",
                color = NexusColors.TextSecondary, fontSize = 14.sp)
            Spacer(Modifier.width(12.dp))
            CircleButton(R.drawable.ic_settings, "NEXUS settings", actions::openSettings, size = 44)
        }
        Text(state.time, fontSize = 56.sp, fontWeight = FontWeight.Light)
        Text(state.date, color = NexusColors.TextSecondary, fontSize = 15.sp)
    }
}

@Composable
fun ConnectivitySection(state: DashboardState, actions: DashboardActions) {
    val net = state.network
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Connectivity")
        if (net == null) {
            LoadingBar()
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortcutTile(
                R.drawable.ic_wifi, "Wi-Fi",
                when {
                    net.wifiConnected -> "Connected"
                    net.wifi == RadioState.ON -> "On"
                    net.wifi == RadioState.OFF -> "Off"
                    else -> "Unavailable"
                },
                net.wifi == RadioState.ON,
                { actions.openScreen(SystemScreen.WIFI) },
                Modifier.weight(1f),
            )
            ShortcutTile(
                R.drawable.ic_bluetooth, "Bluetooth",
                when (net.bluetooth) {
                    RadioState.ON -> "On"
                    RadioState.OFF -> "Off"
                    RadioState.UNAVAILABLE -> "Unavailable"
                },
                net.bluetooth == RadioState.ON,
                { actions.openScreen(SystemScreen.BLUETOOTH) },
                Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortcutTile(
                R.drawable.ic_mobile_data, "Mobile data",
                if (net.cellularActive) "In use" else "Settings",
                net.cellularActive,
                { actions.openScreen(SystemScreen.MOBILE_NETWORK) },
                Modifier.weight(1f),
            )
            ShortcutTile(
                R.drawable.ic_airplane, "Airplane",
                if (net.airplaneMode) "On" else "Off",
                net.airplaneMode,
                { actions.openScreen(SystemScreen.AIRPLANE) },
                Modifier.weight(1f),
            )
        }
        if (!state.permissions.bluetoothConnect) {
            TextButton(onClick = actions::requestBluetooth) {
                Text("Enable live Bluetooth status")
            }
        }
    }
}

@Composable
fun DisplaySection(state: DashboardState, actions: DashboardActions) {
    val brightness = state.brightness
    Column {
        SectionTitle("Display")
        NexusCard(Modifier.animateContentSize()) {
            if (brightness == null) {
                LoadingBar()
                return@NexusCard
            }
            ValueRow("Brightness",
                brightness.fraction?.let { "${(it * 100).roundToInt()}%" } ?: "Unknown")
            NexusSlider(
                brightness.fraction ?: 0f, actions::setBrightness, "Screen brightness",
                R.drawable.ic_brightness, enabled = brightness.canWrite,
            )
            if (!brightness.canWrite) {
                Hint("To change brightness, Android needs you to allow \"Modify system settings\".")
                TextButton(onClick = actions::requestWriteSettings) { Text("Allow") }
            } else if (brightness.automatic) {
                Hint("Auto brightness is on. Moving the slider switches to manual.")
            }
            LinkRow("Display settings", { actions.openScreen(SystemScreen.DISPLAY) })
        }
    }
}

@Composable
fun SoundSection(state: DashboardState, actions: DashboardActions) {
    val volume = state.volume
    Column {
        SectionTitle("Sound")
        NexusCard {
            if (volume == null) {
                LoadingBar()
                return@NexusCard
            }
            volume.streams.forEach { item ->
                val icon = when {
                    item.muted -> R.drawable.ic_volume_off
                    item.stream == VolumeStream.RING -> R.drawable.ic_ring
                    item.stream == VolumeStream.NOTIFICATION -> R.drawable.ic_notification
                    else -> R.drawable.ic_volume
                }
                ValueRow(item.stream.label, "${(item.fraction * 100).roundToInt()}%")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NexusSlider(
                        item.fraction, { actions.setVolume(item.stream, it) },
                        "${item.stream.label} volume", icon,
                        Modifier.weight(1f), enabled = !volume.fixed,
                    )
                    CircleButton(
                        R.drawable.ic_volume_off,
                        (if (item.muted) "Unmute " else "Mute ") + item.stream.label,
                        { actions.toggleMute(item.stream) },
                        active = item.muted, enabled = !volume.fixed,
                    )
                }
            }
            if (volume.fixed) Hint("This device uses a fixed volume.")
            else Hint("Ringtone and notification volume may be linked on this phone.")
            LinkRow("Sound settings", { actions.openScreen(SystemScreen.SOUND) })
        }
    }
}

@Composable
fun QuickActionsSection(state: DashboardState, actions: DashboardActions) {
    Column {
        SectionTitle("Quick actions")
        NexusCard {
            Row(Modifier.fillMaxWidth()) {
                QuickAction(
                    R.drawable.ic_flashlight, "Torch", actions::toggleTorch, Modifier.weight(1f),
                    active = state.torch.enabled,
                    enabled = state.torch.hasTorch && state.torch.available,
                )
                QuickAction(R.drawable.ic_wifi, "Wi-Fi",
                    { actions.openScreen(SystemScreen.WIFI) }, Modifier.weight(1f))
                QuickAction(R.drawable.ic_bluetooth, "Bluetooth",
                    { actions.openScreen(SystemScreen.BLUETOOTH) }, Modifier.weight(1f))
                QuickAction(R.drawable.ic_mobile_data, "Network",
                    { actions.openScreen(SystemScreen.MOBILE_NETWORK) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, color = NexusColors.TextSecondary)
    }
}

@Composable
fun Hint(text: String) {
    Text(text, color = NexusColors.TextSecondary, fontSize = 12.sp)
}
