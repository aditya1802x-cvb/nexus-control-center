package com.nexus.control.ui.dashboard

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.control.R
import com.nexus.control.data.UserSettings
import com.nexus.control.system.PermissionState
import com.nexus.control.system.SystemScreen
import com.nexus.control.tiles.NexusBatteryTileService
import com.nexus.control.tiles.NexusBluetoothTileService
import com.nexus.control.tiles.NexusFlashlightTileService
import com.nexus.control.tiles.NexusMediaTileService
import com.nexus.control.tiles.NexusWifiTileService
import com.nexus.control.ui.components.CircleButton
import com.nexus.control.ui.components.LinkRow
import com.nexus.control.ui.components.NexusCard
import com.nexus.control.ui.components.SectionTitle
import com.nexus.control.ui.theme.NexusTheme

private data class TileEntry(val service: Class<*>, val label: Int, val icon: Int)

private val tileEntries = listOf(
    TileEntry(NexusFlashlightTileService::class.java, R.string.tile_flashlight, R.drawable.ic_flashlight),
    TileEntry(NexusWifiTileService::class.java, R.string.tile_wifi, R.drawable.ic_wifi),
    TileEntry(NexusBluetoothTileService::class.java, R.string.tile_bluetooth, R.drawable.ic_bluetooth),
    TileEntry(NexusBatteryTileService::class.java, R.string.tile_battery, R.drawable.ic_battery),
    TileEntry(NexusMediaTileService::class.java, R.string.tile_media, R.drawable.ic_music),
)

@Composable
fun SettingsScreen(
    settings: UserSettings,
    permissions: PermissionState,
    actions: DashboardActions,
    onBack: () -> Unit,
    onHaptics: (Boolean) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleButton(R.drawable.ic_back, "Back", onBack, size = 44)
            Spacer(Modifier.width(14.dp))
            Text("Settings", fontSize = 22.sp)
        }
        Column {
            SectionTitle("Feel")
            NexusCard {
                Toggle("Haptic feedback", settings.haptics, onHaptics)
                Toggle("Reduce motion", settings.reduceMotion, onReduceMotion)
            }
        }
        Column {
            SectionTitle("Access")
            NexusCard {
                LinkRow("Modify system settings", actions::requestWriteSettings,
                    "For the brightness slider · ${granted(permissions.writeSettings)}")
                LinkRow("Notification access", actions::requestNotificationAccess,
                    "For media controls · ${granted(permissions.notificationAccess)}")
                LinkRow("Nearby devices", actions::requestBluetooth,
                    "Optional live Bluetooth status · ${granted(permissions.bluetoothConnect)}")
                LinkRow("App info", { actions.openScreen(SystemScreen.APP_DETAILS) },
                    "Autostart, battery limits, restricted settings")
            }
        }
        Column {
            SectionTitle("Quick Settings tiles")
            NexusCard {
                tileEntries.forEach { entry ->
                    val name = context.getString(entry.label)
                    LinkRow("Add $name", { addTile(context, entry, onMessage) })
                }
            }
        }
    }
}

private fun granted(value: Boolean) = if (value) "Allowed" else "Not allowed"

private fun addTile(context: Context, entry: TileEntry, onMessage: (String) -> Unit) {
    val manual = "Pull down Quick Settings, tap Edit, then drag the Nexus tile into place."
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return onMessage(manual)
    context.getSystemService(StatusBarManager::class.java).requestAddTileService(
        ComponentName(context, entry.service),
        context.getString(entry.label),
        Icon.createWithResource(context, entry.icon),
        context.mainExecutor,
    ) { result ->
        onMessage(
            when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tile added"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Tile already added"
                else -> manual
            },
        )
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

@Preview(widthDp = 360, backgroundColor = 0xFF171717, showBackground = true)
@Composable
private fun SettingsPreview() {
    NexusTheme {
        SettingsScreen(UserSettings(), PermissionState(), object : DashboardActions {}, {}, {}, {}, {})
    }
}
