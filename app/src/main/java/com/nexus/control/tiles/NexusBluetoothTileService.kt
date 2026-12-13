package com.nexus.control.tiles

import android.service.quicksettings.Tile
import com.nexus.control.R
import com.nexus.control.system.RadioState
import com.nexus.control.system.SystemScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NexusBluetoothTileService : BaseNexusTileService() {
    override fun models(): Flow<TileModel> = container.network.observe().map { net ->
        val (state, subtitle) = when (net.bluetooth) {
            RadioState.ON -> Tile.STATE_ACTIVE to "On"
            RadioState.OFF -> Tile.STATE_INACTIVE to "Off"
            RadioState.UNAVAILABLE -> Tile.STATE_UNAVAILABLE to "Unavailable"
        }
        TileModel(state, getString(R.string.tile_bluetooth), subtitle, R.drawable.ic_bluetooth)
    }

    override fun onClick() {
        super.onClick()
        openSystemScreen(SystemScreen.BLUETOOTH)
    }
}
