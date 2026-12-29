package by.tigre.media.platform.player.view

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalCoverTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalCoverLayerVisible = staticCompositionLocalOf { true }

/** Wraps the stack holding both players, so the cover can fly from one to the other. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CoverTransitionLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalCoverTransitionScope provides this, content = content)
    }
}

/** One screen of that stack. [visible] tells whether the stack is heading to this screen. */
@Composable
fun CoverTransitionLayer(visible: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCoverLayerVisible provides visible, content = content)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.sharedCover(identity: Any): Modifier {
    val scope = LocalCoverTransitionScope.current ?: return this
    return with(scope) {
        sharedElementWithCallerManagedVisibility(
            sharedContentState = rememberSharedContentState(identity),
            visible = LocalCoverLayerVisible.current,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 320f) },
        )
    }
}
