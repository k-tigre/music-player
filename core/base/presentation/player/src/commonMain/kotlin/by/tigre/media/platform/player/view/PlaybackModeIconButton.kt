package by.tigre.media.platform.player.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration

@Composable
fun PlaybackModeIconButton(
    onClick: () -> Unit,
    active: Boolean,
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    containerSize: Dp = 40.dp,
    activeIconTint: Color = MaterialTheme.colorScheme.primary,
    activeBackground: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
    inactiveIconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
) {
    val iconTint by animateColorAsState(
        targetValue = if (active) activeIconTint else inactiveIconTint,
        animationSpec = tween(MotionDuration.ControlMillis),
        label = "playbackModeTint",
    )
    val background by animateColorAsState(
        targetValue = if (active) activeBackground else Color.Transparent,
        animationSpec = tween(MotionDuration.ControlMillis),
        label = "playbackModeBackground",
    )
    IconButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minWidth = containerSize, minHeight = containerSize),
    ) {
        Box(
            modifier = Modifier
                .size(containerSize)
                .clip(CircleShape)
                .background(background),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = imageVector,
                transitionSpec = {
                    val spec = tween<Float>(MotionDuration.ControlMillis)
                    (scaleIn(initialScale = 0.85f, animationSpec = spec) + fadeIn(spec))
                        .togetherWith(scaleOut(targetScale = 0.85f, animationSpec = spec) + fadeOut(spec))
                },
                label = "playbackModeIcon",
            ) { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                    tint = iconTint,
                )
            }
        }
    }
}
