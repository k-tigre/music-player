package by.tigre.audiobook.core.presentation.audiobook_catalog.view

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import by.tigre.audiobook.core.presentation.audiobook_catalog.component.RootAudiobookCatalogComponent
import by.tigre.audiobook.core.presentation.audiobook_catalog.component.RootAudiobookCatalogComponent.AudiobookCatalogChild
import by.tigre.audiobook.core.presentation.audiobook_catalog.di.AudiobookCatalogViewProvider
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState

class RootAudiobookCatalogView(
    private val component: RootAudiobookCatalogComponent,
    private val viewProvider: AudiobookCatalogViewProvider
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
                is AudiobookCatalogChild.FolderSelection ->
                    viewProvider.createFolderSelectionView(child.component).Draw(modifier)

                is AudiobookCatalogChild.BookList ->
                    viewProvider.createBookListView(child.component).Draw(modifier)

                is AudiobookCatalogChild.Settings ->
                    viewProvider.createSettingsHubView(child.component).Draw(modifier)

                is AudiobookCatalogChild.Theme ->
                    viewProvider.createThemeSettingsView(child.component).Draw(modifier)

                is AudiobookCatalogChild.About ->
                    viewProvider.createAboutView(child.component).Draw(modifier)
            }
        }
    }
}
