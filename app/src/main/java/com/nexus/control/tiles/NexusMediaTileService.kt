package com.nexus.control.tiles

import android.service.quicksettings.Tile
import com.nexus.control.R
import com.nexus.control.media.MediaCommand
import com.nexus.control.media.MediaState
import com.nexus.control.ui.dashboard.Destination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Tap plays or pauses; if that is not possible it opens the media section. */
class NexusMediaTileService : BaseNexusTileService() {
    override fun models(): Flow<TileModel> = container.media.observe().map { media ->
        val label = getString(R.string.tile_media)
        when (media) {
            // Not STATE_UNAVAILABLE: that would block the tap that leads to the permission screen.
            MediaState.NoAccess ->
                TileModel(Tile.STATE_INACTIVE, label, "Needs access", R.drawable.ic_music)
            MediaState.Idle ->
                TileModel(Tile.STATE_INACTIVE, label, "Nothing playing", R.drawable.ic_music)
            is MediaState.Active -> TileModel(
                state = if (media.playing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE,
                label = media.title,
                subtitle = if (media.playing) "Playing" else "Paused",
                icon = if (media.playing) R.drawable.ic_pause else R.drawable.ic_play,
            )
        }
    }

    override fun onClick() {
        super.onClick()
        if (!container.media.send(MediaCommand.PLAY_PAUSE)) openDashboard(Destination.MEDIA)
    }
}
