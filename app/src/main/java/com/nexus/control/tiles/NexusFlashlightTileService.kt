package com.nexus.control.tiles

import android.service.quicksettings.Tile
import com.nexus.control.R
import com.nexus.control.ui.dashboard.Destination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NexusFlashlightTileService : BaseNexusTileService() {
    override fun models(): Flow<TileModel> = container.torch.state.map { torch ->
        val (state, subtitle) = when {
            !torch.hasTorch -> Tile.STATE_UNAVAILABLE to "No flash"
            !torch.available -> Tile.STATE_UNAVAILABLE to "Camera in use"
            torch.enabled -> Tile.STATE_ACTIVE to "On"
            else -> Tile.STATE_INACTIVE to "Off"
        }
        TileModel(state, getString(R.string.tile_flashlight), subtitle, R.drawable.ic_flashlight)
    }

    override fun onClick() {
        super.onClick()
        if (!container.torch.toggle()) openDashboard(Destination.QUICK_ACTIONS)
    }
}
