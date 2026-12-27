package by.tigre.media.platform.player.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import by.tigre.media.platform.player.component.PlayerItem
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration

/**
 * Direction of the next track change. [onPrevious] arms one backward slide;
 * every other change, including auto-advance, enters from the end.
 *
 * The flag is cleared in [LaunchedEffect] after the new identity is composed.
 * Clearing it on every recomposition would drop a prev-click that has not yet
 * produced a new item.
 */
internal class TrackMotion {
    private var pendingBackward: Boolean = false

    fun onNext() {
        pendingBackward = false
    }

    fun onPrevious() {
        pendingBackward = true
    }

    @Composable
    fun entersFromEnd(identity: Any): Boolean {
        val fromEnd = remember(identity) { !pendingBackward }
        LaunchedEffect(identity) {
            pendingBackward = false
        }
        return fromEnd
    }
}

internal fun PlayerItem.motionIdentity(): Any =
    motionKey ?: Triple(title, subtitle, coverUri)

@Composable
internal fun TrackMotionContent(
    item: PlayerItem,
    motion: TrackMotion,
    modifier: Modifier = Modifier,
    content: @Composable (PlayerItem) -> Unit,
) {
    val identity = item.motionIdentity()
    val fromEnd = motion.entersFromEnd(identity)
    val slideSpec = tween<IntOffset>(MotionDuration.MediaMillis)
    val fadeSpec = tween<Float>(MotionDuration.MediaMillis)
    AnimatedContent(
        modifier = modifier,
        targetState = item,
        contentKey = { it.motionIdentity() },
        transitionSpec = {
            val enterOffset: (Int) -> Int = if (fromEnd) {
                { fullWidth -> fullWidth }
            } else {
                { fullWidth -> -fullWidth }
            }
            val exitOffset: (Int) -> Int = if (fromEnd) {
                { fullWidth -> -fullWidth }
            } else {
                { fullWidth -> fullWidth }
            }
            (slideInHorizontally(slideSpec, enterOffset) + fadeIn(fadeSpec))
                .togetherWith(slideOutHorizontally(slideSpec, exitOffset) + fadeOut(fadeSpec))
        },
        label = "trackMotion",
    ) { animatedItem ->
        content(animatedItem)
    }
}
