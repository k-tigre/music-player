package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import com.arkivanov.decompose.extensions.compose.stack.animation.Direction
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimator
import com.arkivanov.decompose.extensions.compose.stack.animation.isEnter
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimator
import kotlin.math.abs

object MotionDuration {
    const val ControlMillis = 150
    const val RevealMillis = 200
    const val SiblingMillis = 240
    const val DesktopSiblingMillis = 180
    const val ListItemMillis = 280
    const val PlayerLayerMillis = 420
    const val MediaMillis = 400
}

/**
 * Horizontal or vertical stack slide whose direction follows [forward], not the
 * Decompose push/pop flag. Tab switches use [bringToFront], which always reports
 * a push, so the visual order has to be decided by the caller.
 */
fun directedStackSlide(
    forward: Boolean,
    orientation: Orientation = Orientation.Horizontal,
    durationMillis: Int = MotionDuration.SiblingMillis,
): StackAnimator =
    stackAnimator(tween(durationMillis)) { factor, _, content ->
        val signed = if (forward) factor else -factor
        content(Modifier.motionOffset(signed, orientation))
    }

fun tabSlideAnimator(
    childIndex: Int,
    otherIndex: Int,
    direction: Direction,
    durationMillis: Int = MotionDuration.SiblingMillis,
): StackAnimator {
    val toIndex = if (direction.isEnter) childIndex else otherIndex
    val fromIndex = if (direction.isEnter) otherIndex else childIndex
    return directedStackSlide(
        forward = toIndex > fromIndex,
        durationMillis = durationMillis,
    )
}

/**
 * Opens a screen over another one: the front layer rises and fades in, the back one recedes; closing runs it back.
 * [isFront] is the role of the screen, not its place in the stack: AudioBook keeps the player at the root.
 * Only draw-time transforms are used. The layout stays final, so shared elements fly straight to their place.
 */
fun layerStackAnimator(
    isFront: Boolean,
    durationMillis: Int = MotionDuration.PlayerLayerMillis,
): StackAnimator =
    stackAnimator(tween(durationMillis, easing = FastOutSlowInEasing)) { factor, _, content ->
        val hidden = abs(factor)
        content(
            Modifier
                .zIndex(if (isFront) 1f else 0f)
                .graphicsLayer {
                    if (isFront) {
                        // Opaque halfway through: two half-transparent screens would mix their texts.
                        alpha = ((1f - hidden) * 2f).coerceAtMost(1f)
                        translationY = size.height * 0.14f * hidden
                    } else {
                        scaleX = 1f - 0.06f * hidden
                        scaleY = 1f - 0.06f * hidden
                    }
                },
        )
    }

private fun Modifier.motionOffset(factor: Float, orientation: Orientation): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val distance = if (orientation == Orientation.Horizontal) placeable.width else placeable.height
        val offset = (distance * factor).toInt()
        val x = if (orientation == Orientation.Horizontal) offset else 0
        val y = if (orientation == Orientation.Vertical) offset else 0
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(x, y)
        }
    }
