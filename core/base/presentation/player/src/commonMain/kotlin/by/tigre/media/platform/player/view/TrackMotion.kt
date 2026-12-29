package by.tigre.media.platform.player.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import by.tigre.media.platform.player.component.PlayerItem
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private val BackwardIntentLifetime = 1500.milliseconds

/**
 * Direction of the next track change. [onPrevious] arms one backward move;
 * every other change, including auto-advance, enters from the end.
 *
 * The intent expires: "previous" on the first track changes nothing, and it must not
 * turn the next auto-advance around.
 */
internal class TrackMotion {
    private var backwardIntent: TimeMark? = null

    fun onNext() {
        backwardIntent = null
    }

    fun onPrevious() {
        backwardIntent = TimeSource.Monotonic.markNow()
    }

    @Composable
    fun entersFromEnd(identity: Any): Boolean {
        val fromEnd = remember(identity) {
            val intent = backwardIntent
            intent == null || intent.elapsedNow() > BackwardIntentLifetime
        }
        LaunchedEffect(identity) {
            backwardIntent = null
        }
        return fromEnd
    }
}

internal fun PlayerItem.motionIdentity(): Any =
    motionKey ?: Triple(title, subtitle, coverUri)

/** Track texts: a short directed slide, so they follow the cover instead of competing with it. */
@Composable
internal fun TrackTextMotion(
    item: PlayerItem,
    fromEnd: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (PlayerItem) -> Unit,
) {
    AnimatedContent(
        modifier = modifier,
        targetState = item,
        contentKey = { it.motionIdentity() },
        transitionSpec = {
            val sign = if (fromEnd) 1 else -1
            ContentTransform(
                targetContentEnter = slideInHorizontally(
                    tween(MotionDuration.MediaMillis, delayMillis = TextEnterDelayMillis),
                ) { sign * it / 4 } + fadeIn(tween(MotionDuration.SiblingMillis, delayMillis = TextEnterDelayMillis)),
                initialContentExit = slideOutHorizontally(tween(MotionDuration.SiblingMillis)) { -sign * it / 4 } +
                    fadeOut(tween(MotionDuration.ControlMillis)),
                sizeTransform = null,
            )
        },
        label = "trackText",
    ) { animatedItem ->
        content(animatedItem)
    }
}

private class CrossfadeLayer<T>(val state: T, val alpha: Animatable<Float, AnimationVector1D>)

/**
 * Fades new content in over the old one, which stays until the new one is opaque.
 * A regular Crossfade makes both translucent and dips to the background midway,
 * and AnimatedContent does the same when tracks are skipped faster than it fades.
 */
@Composable
internal fun <T> OverlayCrossfade(
    targetState: T,
    durationMillis: Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val layers = remember { mutableStateListOf(CrossfadeLayer(targetState, Animatable(1f))) }
    LaunchedEffect(targetState) {
        if (layers.last().state != targetState) {
            layers += CrossfadeLayer(targetState, Animatable(0f))
        }
        layers.last().alpha.animateTo(1f, tween(durationMillis))
        layers.removeRange(0, layers.lastIndex)
    }
    Box(modifier) {
        layers.forEach { layer ->
            key(layer) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = layer.alpha.value }) {
                    content(layer.state)
                }
            }
        }
    }
}

private const val TextEnterDelayMillis = 80
