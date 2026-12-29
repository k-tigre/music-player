package by.tigre.media.platform.player.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import by.tigre.media.platform.tools.platform.compose.view.LocalSheetState
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import by.tigre.media.platform.tools.platform.compose.view.sharedCover
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

internal const val CoverCornerFraction = 0.07f
private val CoverShape = RoundedCornerShape(percent = (CoverCornerFraction * 100).roundToInt())
private const val CoverElevationFraction = 0.045f

/** Corners and shadow are relative to the size, so they stay continuous while the cover flies between the players. */
internal fun Modifier.coverSurface(): Modifier = graphicsLayer {
    shadowElevation = size.width * CoverElevationFraction
    shape = CoverShape
    clip = true
}

/** Resizes in layout, not in a layer: a shared element starts its flight from these bounds. */
private fun Modifier.layoutScale(scale: () -> Float): Modifier = layout { measurable, constraints ->
    val width = (constraints.maxWidth * scale()).roundToInt()
    val height = (constraints.maxHeight * scale()).roundToInt()
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { placeable.place(0, 0) }
}

private val CoverGap = 32.dp
private val SwipeVelocity = 700.dp
private const val SwipeFraction = 0.22f
private const val SideScale = 0.82f
private const val PausedScale = 0.9f
private const val PullScale = 0.45f

/** The light goes out in the first quarter of the pull: the cover leaves without it. */
private const val GlowPullFade = 4f

/**
 * The big cover. It slides with the track direction, follows the finger when [swipeEnabled]
 * and settles back a little while playback is paused.
 */
@Composable
internal fun CoverStage(
    stage: PlayerStage,
    fromEnd: Boolean,
    isPlaying: Boolean,
    swipeEnabled: Boolean,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    placeholder: Painter,
    modifier: Modifier = Modifier,
    glow: CoverGlowState? = null,
) {
    val density = LocalDensity.current
    val sheet = LocalSheetState.current
    val gapPx = with(density) { CoverGap.roundToPx() }
    val swipeVelocityPx = with(density) { SwipeVelocity.toPx() }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else PausedScale,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "coverPlayScale",
    )

    AnimatedContent(
        modifier = modifier,
        targetState = stage,
        contentKey = { it.item.motionIdentity() },
        contentAlignment = Alignment.Center,
        transitionSpec = {
            val sign = if (fromEnd) 1 else -1
            val move = spring(
                dampingRatio = 0.88f,
                stiffness = 300f,
                visibilityThreshold = IntOffset.VisibilityThreshold,
            )
            val scale = spring<Float>(dampingRatio = 0.88f, stiffness = 300f)
            ContentTransform(
                targetContentEnter = slideInHorizontally(move) { sign * (it + gapPx) } + scaleIn(scale, SideScale),
                initialContentExit = slideOutHorizontally(move) { -sign * (it + gapPx) } + scaleOut(scale, SideScale) +
                    fadeOut(tween(MotionDuration.SiblingMillis, delayMillis = MotionDuration.ControlMillis)),
                sizeTransform = null,
            )
        },
        label = "coverStage",
    ) { shown ->
        val drag = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val restScale = { playScale * (1f - PullScale * (sheet?.dragFraction ?: 0f)) }
        Box(modifier = Modifier.fillMaxSize().wrapContentSize().aspectRatio(1f), contentAlignment = Alignment.Center) {
            if (glow != null) {
                CoverGlow(
                    glow = glow,
                    coverColor = shown.art?.dominantColor,
                    visibility = { (1f - GlowPullFade * (sheet?.dragFraction ?: 0f)).coerceAtLeast(0f) },
                    modifier = Modifier
                        .layoutScale(restScale)
                        .graphicsLayer { translationX = drag.value },
                )
            }
            Box(
                modifier = Modifier
                    .layoutScale(restScale)
                    .sharedCover(shown.item.motionIdentity())
                    .draggable(
                        orientation = Orientation.Horizontal,
                        enabled = swipeEnabled,
                        state = rememberDraggableState { delta ->
                            // Undispatched: the release comes right after the last move and must see the whole path.
                            scope.launch(start = CoroutineStart.UNDISPATCHED) { drag.snapTo(drag.value + delta) }
                        },
                        onDragStopped = { velocity ->
                            val flung = abs(velocity) > swipeVelocityPx && velocity * drag.value > 0f
                            val pulled = abs(drag.value) > coverWidthPx(drag) * SwipeFraction
                            if (flung || pulled) {
                                if (drag.value < 0f) onNext() else onPrevious()
                                // The new cover replaces this one. If it does not come, there is no such track.
                                delay(MotionDuration.MediaMillis.toLong())
                            }
                            if (transition.targetState == EnterExitState.Visible) {
                                drag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
                            }
                        },
                    )
                    .graphicsLayer {
                        drag.updateBounds(-size.width, size.width)
                        val pull = drag.value / size.width
                        val scale = 1f - 0.08f * pull.absoluteValue
                        translationX = drag.value
                        rotationZ = pull * 5f
                        scaleX = scale
                        scaleY = scale
                    }
                    .coverSurface(),
            ) {
                OverlayCrossfade(
                    targetState = shown.art,
                    durationMillis = MotionDuration.SiblingMillis,
                    modifier = Modifier.fillMaxSize(),
                ) { art ->
                    CoverArtImage(art = art, placeholder = placeholder, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

/** The drag is bounded by the cover width, see the layer block above. */
private fun coverWidthPx(drag: Animatable<Float, *>): Float = drag.upperBound ?: Float.MAX_VALUE
