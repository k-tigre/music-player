package by.tigre.music.player.core.presentation.catalog.view

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import by.tigre.music.player.core.data.catalog.AlbumArtProvider
import by.tigre.music.player.core.entiry.catalog.Album
import by.tigre.music.player.core.entiry.catalog.Artist
import by.tigre.music.player.core.presentation.catalog.component.AlbumListComponent
import by.tigre.media.platform.presentation.ScreenContentState
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.CoverThumbnail
import by.tigre.media.platform.tools.platform.compose.view.CardWithPopup
import by.tigre.media.platform.tools.platform.compose.view.FavoriteHeartButton
import by.tigre.media.platform.tools.platform.compose.view.bottomBarListContentPadding
import by.tigre.media.platform.tools.platform.compose.view.ErrorScreen
import by.tigre.media.platform.tools.platform.compose.view.PopupAction
import by.tigre.media.platform.tools.platform.compose.view.ProgressIndicator
import by.tigre.media.platform.tools.platform.compose.view.ProgressIndicatorSize
import by.tigre.media.platform.tools.platform.compose.view.sharedCover
import `by`.tigre.music.player.core.presentation.catalog.resources.Res
import `by`.tigre.music.player.core.presentation.catalog.resources.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

class AlbumListView(
    private val component: AlbumListComponent,
    private val albumArtProvider: AlbumArtProvider,
) : ComposableView {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Draw(modifier: Modifier) {
        Scaffold(
            modifier = modifier,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(Modifier.padding(horizontal = 48.dp)) {
                            Text(
                                text = stringResource(Res.string.screen_albums_of),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(alignment = Alignment.CenterHorizontally)
                            )
                            Text(
                                text = component.artist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.align(alignment = Alignment.CenterHorizontally)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = component::onBackClicked) {
                            Icon(
                                imageVector = Icons.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.cd_back)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = component::retry) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(Res.string.cd_reload)
                            )
                        }
                    }
                )
            },
            content = { paddingValues ->
                val screenState by component.screenState.collectAsState()
                val removePrompt by component.removePrompt.collectAsState()

                removePrompt?.let { prompt ->
                    RemoveItemDialog(
                        onHide = component::confirmHide,
                        onDeleteForever = component::confirmDeleteForever,
                        onDismiss = component::dismissRemove
                    )
                }

                Crossfade(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    targetState = screenState,
                    animationSpec = tween(500),
                    label = "state"
                ) { state ->

                    when (state) {
                        is ScreenContentState.Loading -> {
                            ProgressIndicator(Modifier.fillMaxSize(), ProgressIndicatorSize.LARGE)
                        }

                        is ScreenContentState.Error -> {
                            ErrorScreen(retryAction = component::retry)
                        }

                        is ScreenContentState.Content -> {
                            DrawContent(albums = state.value)
                        }
                    }
                }
            }
        )
    }

    @Composable
    private fun DrawContent(albums: List<Album>) {
        val likedAlbumIds by component.likedAlbumIds.collectAsState()
        LazyColumn(
            contentPadding = bottomBarListContentPadding(horizontal = 0.dp, top = 16.dp, extraBottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            albums.forEachIndexed { index, album ->
                item {
                    CardWithPopup(
                        modifier = Modifier,
                        title = album.name,
                        onCardClicked = { component.onAlbumClicked(album) },
                        popupActions = listOf(
                            PopupAction(stringResource(Res.string.action_play)) { component.onPlayAlbumClicked(album) },
                            PopupAction(stringResource(Res.string.action_add_to_queue)) { component.onAddToPlayAlbumClicked(album) },
                            PopupAction(stringResource(Res.string.action_add_to_playlist)) {
                                component.onAddAlbumToPlaylistClicked(album)
                            },
                            PopupAction(stringResource(Res.string.action_delete)) { component.onRemoveAlbumClicked(album) },
                        ),
                        descriptions = buildList {
                            if (album.years.isNotBlank()) {
                                add(stringResource(Res.string.catalog_album_years, album.years))
                            }
                            add(stringResource(Res.string.catalog_album_songs_count, album.songCount))
                        },
                        leadingContent = {
                            CoverThumbnail(
                                model = albumArtProvider.albumArtUri(album.id),
                                modifier = Modifier.sharedCover(album.id).clip(FlyingCoverShape),
                                cornerRadius = 0.dp,
                            )
                        },
                        trailingContent = {
                            FavoriteHeartButton(
                                isFavorite = album.id in likedAlbumIds,
                                onClick = { component.onToggleAlbumFavorite(album) },
                            )
                        },
                        showDivider = index < albums.lastIndex,
                    )
                }
            }
        }
    }
}

