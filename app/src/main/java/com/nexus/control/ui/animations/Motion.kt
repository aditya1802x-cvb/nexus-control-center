package com.nexus.control.ui.animations

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import com.nexus.control.data.UserSettings

val LocalUserSettings = compositionLocalOf { UserSettings() }

@Composable
fun <T> nexusSpring(): AnimationSpec<T> =
    if (LocalUserSettings.current.reduceMotion) snap()
    else spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)

/** A light tick that also respects the system's touch-feedback setting. */
@Composable
fun rememberHaptic(): () -> Unit {
    val view = LocalView.current
    val enabled = LocalUserSettings.current.haptics
    return remember(view, enabled) {
        { if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
}

/** Click with a spring press-scale and haptic. */
fun Modifier.pressable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, nexusSpring(), label = "press")
    val haptic = rememberHaptic()
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(
        interactionSource = interaction,
        indication = null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = Role.Button,
    ) {
        haptic()
        onClick()
    }
}

/** Opacity for loading placeholders. */
@Composable
fun loadingAlpha(): Float {
    if (LocalUserSettings.current.reduceMotion) return 0.6f
    val transition = rememberInfiniteTransition(label = "loading")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "loadingAlpha",
    )
    return alpha
}
