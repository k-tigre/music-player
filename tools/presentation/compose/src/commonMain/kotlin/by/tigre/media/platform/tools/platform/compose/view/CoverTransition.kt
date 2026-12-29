package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalCoverTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalCoverLayer = staticCompositionLocalOf { CoverLayer.Target }

enum class CoverLayer {
    /** The screen the stack is heading to, the cover belongs here. */
    Target,

    /** The screen being left, the cover takes off from here. */
    Leaving,

    /** Seen below a pulled down player: the cover is still in the player, its place here is empty. */
    Peeking,
}

/** Wraps a stack of screens showing the same cover, so it can fly from one screen to the other. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CoverTransitionLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalCoverTransitionScope provides this, content = content)
    }
}

/** One screen of that stack. */
@Composable
fun CoverTransitionLayer(layer: CoverLayer, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCoverLayer provides layer, content = content)
}

/** Covers with the same [identity] on two screens are one flying cover. Does nothing outside of [CoverTransitionLayout]. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(identity: Any): Modifier {
    val scope = LocalCoverTransitionScope.current ?: return this
    val layer = LocalCoverLayer.current
    // Not registered as a shared element: a match would make the cover chase the finger instead of following it.
    if (layer == CoverLayer.Peeking) return drawWithContent { }
    return with(scope) {
        sharedElementWithCallerManagedVisibility(
            sharedContentState = rememberSharedContentState(identity),
            visible = layer == CoverLayer.Target,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 320f) },
        )
    }
}
