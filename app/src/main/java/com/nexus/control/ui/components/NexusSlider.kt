package com.nexus.control.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.nexus.control.ui.animations.nexusSpring
import com.nexus.control.ui.animations.rememberHaptic
import com.nexus.control.ui.theme.NexusColors

/**
 * Thick pill slider. Follows the finger exactly while dragging and springs to
 * values changed elsewhere. Horizontal-only drag keeps page scrolling usable.
 */
@Composable
fun NexusSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val target = dragValue ?: value
    val shown by animateFloatAsState(
        target, if (dragValue != null) snap() else nexusSpring(), label = "slider",
    )
    val change by rememberUpdatedState(onValueChange)
    val haptic by rememberUpdatedState(rememberHaptic())

    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NexusColors.SurfaceHigh)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                if (enabled) {
                    setProgress { change(it.coerceIn(0f, 1f)); true }
                } else {
                    disabled()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    haptic()
                    change((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        haptic()
                        dragValue = (offset.x / size.width).coerceIn(0f, 1f)
                    },
                    onDragEnd = { dragValue = null },
                    onDragCancel = { dragValue = null },
                ) { pointer, _ ->
                    pointer.consume()
                    val next = (pointer.position.x / size.width).coerceIn(0f, 1f)
                    dragValue = next
                    change(next)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth(shown.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(if (enabled) NexusColors.Active else NexusColors.Inactive),
        )
        // Icon flips colour once the fill passes underneath it.
        Icon(
            painterResource(icon), null,
            tint = if (shown > 0.14f) NexusColors.Background else NexusColors.Text,
            modifier = Modifier.padding(start = 16.dp).size(22.dp),
        )
    }
}
