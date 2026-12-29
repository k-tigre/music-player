package by.tigre.media.platform.player.view

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

private const val PressedScale = 0.92f

/** [containerColor] turns the button into a filled circle of [containerSize]. */
@Composable
fun PlayPauseIconButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 56.dp,
    contentDescription: String? = null,
    tint: Color = Color.Unspecified,
    containerColor: Color = Color.Transparent,
    containerSize: Dp = Dp.Unspecified,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "playPausePress",
    )
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(containerSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interactionSource,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = if (tint == Color.Unspecified) LocalContentColor.current else tint,
        ),
    ) {
        AnimatedPlayPauseIcon(
            isPlaying = isPlaying,
            iconSize = iconSize,
            contentDescription = contentDescription,
        )
    }
}

/** Two halves of the triangle turn by a quarter and become the two bars. */
@Composable
fun AnimatedPlayPauseIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 40.dp,
    contentDescription: String? = null,
    tint: Color = Color.Unspecified,
) {
    val color = if (tint == Color.Unspecified) LocalContentColor.current else tint
    val progress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "playPauseMorph",
    )
    val path = remember { Path() }
    Canvas(
        modifier = modifier
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .size(iconSize),
    ) {
        path.rewind()
        path.addMorph(PlayTop, PauseTop, progress, size.minDimension / IconGrid)
        path.addMorph(PlayBottom, PauseBottom, progress, size.minDimension / IconGrid)
        rotate(degrees = 90f * progress) {
            drawPath(path, color)
        }
    }
}

private const val IconGrid = 24f

// x, y of four corners on the 24 x 24 grid. The bars lie flat here, the quarter turn sets them upright.
private val PlayTop = floatArrayOf(8f, 5f, 19f, 12f, 19f, 12f, 8f, 12f)
private val PauseTop = floatArrayOf(5f, 6f, 19f, 6f, 19f, 10f, 5f, 10f)
private val PlayBottom = floatArrayOf(8f, 12f, 19f, 12f, 19f, 12f, 8f, 19f)
private val PauseBottom = floatArrayOf(5f, 14f, 19f, 14f, 19f, 18f, 5f, 18f)

private fun Path.addMorph(from: FloatArray, to: FloatArray, progress: Float, scale: Float) {
    for (i in from.indices step 2) {
        val x = lerp(from[i], to[i], progress) * scale
        val y = lerp(from[i + 1], to[i + 1], progress) * scale
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
