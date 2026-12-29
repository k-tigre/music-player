package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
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
 * The old screen fades out completely before the new one appears, so their texts never mix.
 * Draw-only on purpose: a shared cover lands on a layout position, which must not move meanwhile.
 */
fun fadeThroughAnimator(durationMillis: Int = MotionDuration.ListItemMillis): StackAnimator =
    stackAnimator(tween(durationMillis)) { factor, _, content ->
        content(
            Modifier.graphicsLayer {
                val hidden = abs(factor)
                alpha = (1f - hidden * 2f).coerceAtLeast(0f)
                translationY = size.height * FadeThroughTravel * hidden
            }
        )
    }

private const val FadeThroughTravel = 0.03f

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
