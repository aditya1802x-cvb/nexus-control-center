package com.nexus.control.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nexus.control.media.MediaState
import com.nexus.control.system.BatteryState
import com.nexus.control.system.BrightnessState
import com.nexus.control.system.NetworkState
import com.nexus.control.system.RadioState
import com.nexus.control.system.StreamVolume
import com.nexus.control.system.TorchState
import com.nexus.control.system.VolumeState
import com.nexus.control.system.VolumeStream
import com.nexus.control.ui.theme.NexusTheme

@Composable
fun DashboardScreen(
    state: DashboardState,
    actions: DashboardActions,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    // Item order must match the Destination enum.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") { Header(state, actions) }
        item(key = "connectivity") { ConnectivitySection(state, actions) }
        item(key = "display") { DisplaySection(state, actions) }
        item(key = "sound") { SoundSection(state, actions) }
        item(key = "battery") { BatterySection(state, actions) }
        item(key = "media") { MediaSection(state, actions) }
        item(key = "quick") { QuickActionsSection(state, actions) }
    }
}

@Preview(widthDp = 360, heightDp = 1400, backgroundColor = 0xFF171717, showBackground = true)
@Composable
private fun DashboardPreview() {
    NexusTheme {
        DashboardScreen(
            state = DashboardState(
                time = "15:35",
                date = "Sunday, 13 December",
                network = NetworkState(wifi = RadioState.ON, wifiConnected = true,
                    bluetooth = RadioState.OFF),
                brightness = BrightnessState(fraction = 0.6f, canWrite = true),
                volume = VolumeState(VolumeStream.entries.map { StreamVolume(it, 0.5f, false) }),
                battery = BatteryState(percent = 76, charging = true, powerSource = "USB",
                    health = "Good"),
                media = MediaState.Active("Track title", "Artist", null, playing = true,
                    buffering = false, canPrevious = true, canPlayPause = true, canNext = true),
                torch = TorchState(available = true),
            ),
            actions = object : DashboardActions {},
        )
    }
}
