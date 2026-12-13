package com.nexus.control.tiles

import android.service.quicksettings.Tile
import com.nexus.control.R
import com.nexus.control.ui.dashboard.Destination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NexusBatteryTileService : BaseNexusTileService() {
    override fun models(): Flow<TileModel> = container.battery.observe().map { battery ->
        val percent = battery.percent?.let { "$it%" } ?: "--"
        TileModel(
            // Active means power is connected.
            state = if (battery.charging || battery.full) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE,
            label = "${getString(R.string.tile_battery)} $percent",
            subtitle = if (battery.powerSave) "Battery saver on" else battery.statusText,
            icon = R.drawable.ic_battery,
        )
    }

    override fun onClick() {
        super.onClick()
        openDashboard(Destination.BATTERY)
    }
}
