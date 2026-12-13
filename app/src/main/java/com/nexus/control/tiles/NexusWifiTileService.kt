package com.nexus.control.tiles

import android.service.quicksettings.Tile
import com.nexus.control.R
import com.nexus.control.system.RadioState
import com.nexus.control.system.SystemScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NexusWifiTileService : BaseNexusTileService() {
    override fun models(): Flow<TileModel> = container.network.observe().map { net ->
        val (state, subtitle) = when {
            net.wifi == RadioState.UNAVAILABLE -> Tile.STATE_UNAVAILABLE to "Unavailable"
            net.wifiConnected -> Tile.STATE_ACTIVE to "Connected"
            net.wifi == RadioState.ON -> Tile.STATE_ACTIVE to "On"
            else -> Tile.STATE_INACTIVE to "Off"
        }
        TileModel(state, getString(R.string.tile_wifi), subtitle, R.drawable.ic_wifi)
    }

    override fun onClick() {
        super.onClick()
        openSystemScreen(SystemScreen.WIFI)
    }
}
