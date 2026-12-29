package by.tigre.music.player.core.presentation.catalog.view

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import by.tigre.music.player.core.presentation.catalog.component.RootCatalogComponent
import by.tigre.music.player.core.presentation.catalog.component.RootCatalogComponent.CatalogChild
import by.tigre.music.player.core.presentation.catalog.di.CatalogViewProvider
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.CoverLayer
import by.tigre.media.platform.tools.platform.compose.view.CoverTransitionLayer
import by.tigre.media.platform.tools.platform.compose.view.CoverTransitionLayout
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import by.tigre.media.platform.tools.platform.compose.view.fadeThroughAnimator
import com.arkivanov.decompose.FaultyDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState

@OptIn(FaultyDecomposeApi::class)
class RootCatalogView(
    private val component: RootCatalogComponent,
    private val viewProvider: CatalogViewProvider
) : ComposableView {

    @Composable
    override fun Draw(modifier: Modifier) {
        val childStack by component.childStack.subscribeAsState()

        CoverTransitionLayout(modifier.fillMaxSize()) {
            Children(
                stack = childStack,
                modifier = Modifier.fillMaxSize(),
                animation = stackAnimation { child, otherChild, _ ->
                    if (isAlbumPair(child.instance, otherChild.instance)) {
                        fadeThroughAnimator()
                    } else {
                        slide(tween(MotionDuration.SiblingMillis))
                    }
                },
            ) {
                val isTarget = it.instance === childStack.active.instance
                CoverTransitionLayer(if (isTarget) CoverLayer.Target else CoverLayer.Leaving) {
                    when (val child = it.instance) {
                        is CatalogChild.AlbumsList -> {
                            viewProvider.createAlbumsListView(child.component).Draw(Modifier.fillMaxSize())
                        }

                        is CatalogChild.ArtistsList -> {
                            viewProvider.createArtistsListView(child.component).Draw(Modifier.fillMaxSize())
                        }

                        is CatalogChild.SongsList -> {
                            viewProvider.createSongsListView(child.component).Draw(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

/** Relative corners stay the same while the cover changes its size. In a list row they match the other thumbnails. */
internal val FlyingCoverShape = RoundedCornerShape(percent = 15)

/** The album cover flies between these two screens, so the screens themselves must not slide under it. */
private fun isAlbumPair(child: CatalogChild, other: CatalogChild): Boolean =
    (child is CatalogChild.AlbumsList && other is CatalogChild.SongsList) ||
        (child is CatalogChild.SongsList && other is CatalogChild.AlbumsList)
