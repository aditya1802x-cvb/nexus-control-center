package com.nexus.control.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object NexusColors {
    val Background = Color(0xFF171717)
    val Surface = Color(0xFF303030)
    val SurfaceHigh = Color(0xFF414141)
    val Active = Color(0xFFFFFFFF)
    val Inactive = Color(0xFF858585)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFAAAAAA)
}

private val Scheme = darkColorScheme(
    primary = NexusColors.Active,
    onPrimary = NexusColors.Background,
    background = NexusColors.Background,
    onBackground = NexusColors.Text,
    surface = NexusColors.Surface,
    onSurface = NexusColors.Text,
    surfaceVariant = NexusColors.SurfaceHigh,
    onSurfaceVariant = NexusColors.TextSecondary,
    secondaryContainer = NexusColors.SurfaceHigh,
    onSecondaryContainer = NexusColors.Text,
    outline = NexusColors.Inactive,
    surfaceContainerHigh = NexusColors.Surface,
)

@Composable
fun NexusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
