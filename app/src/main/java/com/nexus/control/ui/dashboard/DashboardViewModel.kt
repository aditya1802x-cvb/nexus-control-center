package com.nexus.control.ui.dashboard

import android.app.Application
import android.content.Intent
import android.text.format.DateFormat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.control.appContainer
import com.nexus.control.media.MediaCommand
import com.nexus.control.system.VolumeStream
import com.nexus.control.system.broadcasts
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val container = application.appContainer

    /** Bumped on resume so observers re-register and re-read after visits to system screens. */
    private val refreshTick = MutableStateFlow(0)
    private val volumeTick = MutableStateFlow(0)
    private val permissions = MutableStateFlow(container.permissions.snapshot())

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    private fun <T> live(source: () -> Flow<T>): Flow<T> = refreshTick.flatMapLatest { source() }

    private val clock: Flow<Pair<String, String>> = live {
        app.broadcasts(
            Intent.ACTION_TIME_TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
        ).map { }.onStart { emit(Unit) }.map {
            val now = Date()
            val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
            DateFormat.getTimeFormat(app).format(now) to
                DateFormat.format(datePattern, now).toString()
        }
    }

    val state: StateFlow<DashboardState> = combine(
        clock,
        live { container.network.observe() },
        live { container.brightness.observe() },
        combine(
            live { container.volume.observe() }, volumeTick,
        ) { observed, _ -> container.volume.read().takeIf { it != observed } ?: observed },
        live { container.battery.observe() },
        live { container.media.observe() },
        container.torch.state,
        permissions,
        container.settings.settings,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val time = values[0] as Pair<String, String>
        DashboardState(
            time = time.first,
            date = time.second,
            network = values[1] as com.nexus.control.system.NetworkState,
            brightness = values[2] as com.nexus.control.system.BrightnessState,
            volume = values[3] as com.nexus.control.system.VolumeState,
            battery = values[4] as com.nexus.control.system.BatteryState,
            media = values[5] as com.nexus.control.media.MediaState,
            torch = values[6] as com.nexus.control.system.TorchState,
            permissions = values[7] as com.nexus.control.system.PermissionState,
            settings = values[8] as com.nexus.control.data.UserSettings,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        DashboardState(settings = container.settings.settings.value),
    )

    fun refresh() {
        permissions.value = container.permissions.snapshot()
        refreshTick.update { it + 1 }
    }

    fun rereadVolume() = refreshVolumeSoon()

    fun setBrightness(fraction: Float) {
        if (!container.brightness.setFraction(fraction)) show("Brightness access is not granted")
    }

    fun setVolume(stream: VolumeStream, fraction: Float) {
        if (!container.volume.setFraction(stream, fraction)) showDndMessage()
        refreshVolumeSoon()
    }

    fun toggleMute(stream: VolumeStream) {
        if (!container.volume.toggleMute(stream)) showDndMessage()
        refreshVolumeSoon()
    }

    /** Some devices do not notify observers for every volume write. */
    private fun refreshVolumeSoon() = volumeTick.update { it + 1 }

    fun mediaCommand(command: MediaCommand) {
        if (!container.media.send(command)) show("No active media session")
    }

    fun toggleTorch() {
        if (!container.torch.toggle()) show("Flashlight is unavailable right now")
    }

    fun setHaptics(value: Boolean) = container.settings.setHaptics(value)

    fun setReduceMotion(value: Boolean) = container.settings.setReduceMotion(value)

    fun show(message: String) {
        messageChannel.trySend(message)
    }

    private fun showDndMessage() =
        show("Android blocked this change. Turn off Do Not Disturb or use Sound settings.")
}
