package com.nexus.control.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.control.R
import com.nexus.control.ui.animations.loadingAlpha
import com.nexus.control.ui.animations.pressable
import com.nexus.control.ui.theme.NexusColors

val CardShape = RoundedCornerShape(24.dp)

@Composable
fun NexusCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(NexusColors.Surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        color = NexusColors.TextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/** Two-column connectivity tile. White when active. */
@Composable
fun ShortcutTile(
    @DrawableRes icon: Int,
    title: String,
    status: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        if (active) NexusColors.Active else NexusColors.Surface, label = "tileBackground",
    )
    val foreground by animateColorAsState(
        if (active) NexusColors.Background else NexusColors.Text, label = "tileForeground",
    )
    Row(
        modifier
            .pressable(onClickLabel = "Open $title settings", onClick = onClick)
            .clip(CardShape)
            .background(background)
            .heightIn(min = 72.dp)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { stateDescription = status },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, tint = foreground, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = foreground, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(status, color = if (active) foreground else NexusColors.TextSecondary,
                fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun CircleButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    size: Int = 48,
) {
    val background by animateColorAsState(
        if (active) NexusColors.Active else NexusColors.SurfaceHigh, label = "circle",
    )
    Box(
        modifier
            .size(size.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(background)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon), null,
            tint = when {
                !enabled -> NexusColors.Inactive
                active -> NexusColors.Background
                else -> NexusColors.Text
            },
            modifier = Modifier.size((size * 0.46f).dp),
        )
    }
}

@Composable
fun QuickAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CircleButton(
            icon,
            if (!enabled) "$label unavailable" else if (active) "$label, on" else label,
            onClick, active = active, enabled = enabled, size = 60,
        )
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = NexusColors.TextSecondary,
            textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
fun LinkRow(title: String, onClick: () -> Unit, subtitle: String? = null) {
    Row(
        Modifier.fillMaxWidth().pressable(onClick = onClick).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, color = NexusColors.TextSecondary, fontSize = 12.sp)
            }
        }
        Icon(painterResource(R.drawable.ic_chevron), null,
            tint = NexusColors.Inactive, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun LoadingBar() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NexusColors.SurfaceHigh.copy(alpha = loadingAlpha()))
            .semantics { contentDescription = "Loading" },
    )
}
