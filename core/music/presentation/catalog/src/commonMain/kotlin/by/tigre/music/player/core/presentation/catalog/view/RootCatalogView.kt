package by.tigre.music.player.core.presentation.catalog.view

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import by.tigre.music.player.core.presentation.catalog.component.RootCatalogComponent
import by.tigre.music.player.core.presentation.catalog.component.RootCatalogComponent.CatalogChild
import by.tigre.music.player.core.presentation.catalog.di.CatalogViewProvider
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState

class RootCatalogView(
    private val component: RootCatalogComponent,
    private val viewProvider: CatalogViewProvider
) : ComposableView {

    @Composable
    override fun Draw(modifier: Modifier) {
        val childStack by component.childStack.subscribeAsState()

        Children(
            stack = childStack,
            modifier = modifier.fillMaxSize(),
            animation = stackAnimation(slide(tween(MotionDuration.SiblingMillis)))
        ) {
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
