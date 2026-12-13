package com.nexus.control.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.control.R
import com.nexus.control.media.MediaCommand
import com.nexus.control.media.MediaState
import com.nexus.control.system.BatteryState
import com.nexus.control.system.SystemScreen
import com.nexus.control.ui.animations.nexusSpring
import com.nexus.control.ui.components.CircleButton
import com.nexus.control.ui.components.LinkRow
import com.nexus.control.ui.components.LoadingBar
import com.nexus.control.ui.components.NexusCard
import com.nexus.control.ui.components.SectionTitle
import com.nexus.control.ui.theme.NexusColors

@Composable
fun BatterySection(state: DashboardState, actions: DashboardActions) {
    Column {
        SectionTitle("Battery")
        NexusCard {
            val battery = state.battery
            if (battery == null) {
                LoadingBar()
                return@NexusCard
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BatteryRing(battery)
                Column(Modifier.padding(start = 16.dp)) {
                    Text(battery.statusText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    battery.health?.let { Hint("Reported health: $it") }
                    battery.temperatureC?.let { Hint("Temperature: $it °C") }
                    Hint(if (battery.powerSave) "Battery saver on" else "Battery saver off")
                }
            }
            LinkRow("Battery saver settings", { actions.openScreen(SystemScreen.BATTERY_SAVER) })
        }
    }
}

@Composable
private fun BatteryRing(battery: BatteryState) {
    val sweep by animateFloatAsState((battery.percent ?: 0) / 100f, nexusSpring(), label = "battery")
    val label = battery.percent?.let { "$it%" } ?: "--"
    Box(
        Modifier.size(88.dp).semantics(mergeDescendants = true) {
            contentDescription = "Battery $label"
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(88.dp)) {
            val stroke = 8.dp.toPx()
            val arc = Size(size.width - stroke, size.height - stroke)
            val origin = Offset(stroke / 2, stroke / 2)
            val style = Stroke(stroke, cap = StrokeCap.Round)
            drawArc(NexusColors.SurfaceHigh, 0f, 360f, false, origin, arc, style = style)
            drawArc(NexusColors.Active, -90f, 360f * sweep, false, origin, arc, style = style)
        }
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MediaSection(state: DashboardState, actions: DashboardActions) {
    Column {
        SectionTitle("Media")
        NexusCard {
            when (val media = state.media) {
                null -> LoadingBar()
                MediaState.NoAccess -> {
                    Hint(
                        "Allow notification access to see what is playing. Android requires it " +
                            "to read media sessions. NEXUS does not read your notifications.",
                    )
                    TextButton(onClick = actions::requestNotificationAccess) { Text("Set up") }
                }
                MediaState.Idle -> Hint("Nothing is playing. Start a track in any media app.")
                is MediaState.Active -> NowPlaying(media, actions)
            }
        }
    }
}

@Composable
private fun NowPlaying(media: MediaState.Active, actions: DashboardActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnimatedContent(
            targetState = media.artwork,
            contentKey = { it?.generationId },
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
            label = "artwork",
        ) { art ->
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(16.dp))
                    .background(NexusColors.SurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (art != null) {
                    Image(art.asImageBitmap(), "Album artwork", Modifier.size(72.dp),
                        contentScale = ContentScale.Crop)
                } else {
                    Icon(painterResource(R.drawable.ic_music), null, tint = NexusColors.Inactive)
                }
            }
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(media.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Text(media.artist, color = NexusColors.TextSecondary, fontSize = 13.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Hint(
                when {
                    media.buffering -> "Buffering…"
                    media.playing -> "Playing"
                    else -> "Paused"
                },
            )
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleButton(R.drawable.ic_previous, "Previous track",
            { actions.mediaCommand(MediaCommand.PREVIOUS) }, enabled = media.canPrevious)
        CircleButton(
            if (media.playing) R.drawable.ic_pause else R.drawable.ic_play,
            if (media.playing) "Pause" else "Play",
            { actions.mediaCommand(MediaCommand.PLAY_PAUSE) },
            active = media.canPlayPause, enabled = media.canPlayPause, size = 60,
        )
        CircleButton(R.drawable.ic_next, "Next track",
            { actions.mediaCommand(MediaCommand.NEXT) }, enabled = media.canNext)
    }
}
