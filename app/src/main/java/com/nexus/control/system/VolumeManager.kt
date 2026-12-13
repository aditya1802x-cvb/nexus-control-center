package com.nexus.control.system

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

enum class VolumeStream(val id: Int, val label: String) {
    MEDIA(AudioManager.STREAM_MUSIC, "Media"),
    RING(AudioManager.STREAM_RING, "Ringtone"),
    NOTIFICATION(AudioManager.STREAM_NOTIFICATION, "Notifications"),
}

data class StreamVolume(
    val stream: VolumeStream,
    val fraction: Float,
    val muted: Boolean,
)

data class VolumeState(val streams: List<StreamVolume> = emptyList(), val fixed: Boolean = false)

class VolumeManager(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)

    fun observe(): Flow<VolumeState> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(read())
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        context.broadcasts(AudioManager.RINGER_MODE_CHANGED_ACTION)
            .onEach { trySend(read()) }
            .launchIn(this)
        trySend(read())
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.conflate()

    fun read() = VolumeState(
        streams = VolumeStream.entries.map { s ->
            val current = audio.getStreamVolume(s.id)
            StreamVolume(
                stream = s,
                fraction = Calculations.volumeFraction(
                    current, audio.getStreamMinVolume(s.id), audio.getStreamMaxVolume(s.id),
                ),
                muted = audio.isStreamMute(s.id) || current == 0,
            )
        },
        fixed = audio.isVolumeFixed,
    )

    /** Returns false when Android refuses (usually a Do Not Disturb restriction). */
    fun setFraction(stream: VolumeStream, fraction: Float): Boolean = guarded {
        val value = Calculations.fractionToVolume(
            fraction, audio.getStreamMinVolume(stream.id), audio.getStreamMaxVolume(stream.id),
        )
        audio.setStreamVolume(stream.id, value, 0)
    }

    fun toggleMute(stream: VolumeStream): Boolean = guarded {
        audio.adjustStreamVolume(stream.id, AudioManager.ADJUST_TOGGLE_MUTE, 0)
    }

    private inline fun guarded(block: () -> Unit): Boolean = try {
        block()
        true
    } catch (e: SecurityException) {
        false
    }
}
