package com.nexus.control.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.nexus.control.system.PermissionManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

sealed interface MediaState {
    data object NoAccess : MediaState
    data object Idle : MediaState
    data class Active(
        val title: String,
        val artist: String,
        val artwork: Bitmap?,
        val playing: Boolean,
        val buffering: Boolean,
        val canPrevious: Boolean,
        val canPlayPause: Boolean,
        val canNext: Boolean,
    ) : MediaState
}

enum class MediaCommand { PREVIOUS, PLAY_PAUSE, NEXT }

class MediaRepository(context: Context, private val permissions: PermissionManager) {
    private val sessions = context.getSystemService(MediaSessionManager::class.java)

    fun observe(): Flow<MediaState> = callbackFlow {
        if (!permissions.hasNotificationAccess()) {
            trySend(MediaState.NoAccess)
            awaitClose()
            return@callbackFlow
        }
        val handler = Handler(Looper.getMainLooper())
        val watched = mutableMapOf<MediaController, MediaController.Callback>()

        fun publish() {
            trySend(toState(pick(watched.keys.toList())))
        }

        fun watch(controllers: List<MediaController>) {
            watched.forEach { (c, cb) -> c.unregisterCallback(cb) }
            watched.clear()
            controllers.forEach { controller ->
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
                    override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
                    override fun onSessionDestroyed() = publish()
                }
                controller.registerCallback(callback, handler)
                watched[controller] = callback
            }
            publish()
        }

        val listener = MediaSessionManager.OnActiveSessionsChangedListener { watch(it.orEmpty()) }
        try {
            sessions.addOnActiveSessionsChangedListener(
                listener, permissions.listenerComponent, handler,
            )
            handler.post { watch(sessions.getActiveSessions(permissions.listenerComponent)) }
        } catch (e: SecurityException) {
            trySend(MediaState.NoAccess)
        }
        awaitClose {
            sessions.removeOnActiveSessionsChangedListener(listener)
            handler.post {
                watched.forEach { (c, cb) -> c.unregisterCallback(cb) }
                watched.clear()
            }
        }
    }.conflate()

    fun send(command: MediaCommand): Boolean {
        val controller = try {
            pick(sessions.getActiveSessions(permissions.listenerComponent))
        } catch (e: SecurityException) {
            null
        } ?: return false
        val controls = controller.transportControls
        when (command) {
            MediaCommand.PREVIOUS -> controls.skipToPrevious()
            MediaCommand.NEXT -> controls.skipToNext()
            MediaCommand.PLAY_PAUSE ->
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause()
                else controls.play()
        }
        return true
    }

    private fun pick(controllers: List<MediaController>): MediaController? =
        controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull()

    private fun toState(controller: MediaController?): MediaState {
        controller ?: return MediaState.Idle
        val metadata = controller.metadata
        val playback = controller.playbackState
        val actions = playback?.actions ?: 0L
        fun can(flag: Long) = actions and flag != 0L
        return MediaState.Active(
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "Unknown track",
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: "Unknown artist",
            artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            playing = playback?.state == PlaybackState.STATE_PLAYING,
            buffering = playback?.state == PlaybackState.STATE_BUFFERING,
            canPrevious = can(PlaybackState.ACTION_SKIP_TO_PREVIOUS),
            canPlayPause = can(PlaybackState.ACTION_PLAY_PAUSE) ||
                can(PlaybackState.ACTION_PLAY) || can(PlaybackState.ACTION_PAUSE),
            canNext = can(PlaybackState.ACTION_SKIP_TO_NEXT),
        )
    }
}
