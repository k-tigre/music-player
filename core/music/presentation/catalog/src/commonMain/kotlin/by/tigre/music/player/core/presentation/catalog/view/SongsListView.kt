package by.tigre.music.player.core.presentation.catalog.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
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
import by.tigre.music.player.core.entiry.catalog.Song
import by.tigre.music.player.core.presentation.catalog.component.SongsListComponent
import by.tigre.media.platform.presentation.ScreenContentState
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.CoverThumbnail
import by.tigre.media.platform.tools.platform.compose.view.CardWithPopup
import by.tigre.media.platform.tools.platform.compose.view.bottomBarListContentPadding
import by.tigre.media.platform.tools.platform.compose.view.ErrorScreen
import by.tigre.media.platform.tools.platform.compose.view.FavoriteHeartButton
import by.tigre.media.platform.tools.platform.compose.view.PopupAction
import by.tigre.media.platform.tools.platform.compose.view.ProgressIndicator
import by.tigre.media.platform.tools.platform.compose.view.ProgressIndicatorSize
import by.tigre.media.platform.tools.platform.compose.view.sharedCover
import `by`.tigre.music.player.core.presentation.catalog.resources.Res
import `by`.tigre.music.player.core.presentation.catalog.resources.*
import org.jetbrains.compose.resources.stringResource

class SongsListView(
    private val component: SongsListComponent,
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
                                text = stringResource(Res.string.screen_songs_of),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = component.album.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall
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

                if (removePrompt != null) {
                    RemoveItemDialog(
                        onHide = component::confirmHide,
                        onDeleteForever = component::confirmDeleteForever,
                        onDismiss = component::dismissRemove
                    )
                }

                DrawContent(
                    state = screenState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )
            }
        )
    }

    @Composable
    private fun DrawContent(state: ScreenContentState<List<Song>>, modifier: Modifier) {
        val favoriteIds by component.favoriteIds.collectAsState()
        LazyColumn(
            modifier = modifier,
            contentPadding = bottomBarListContentPadding(horizontal = 0.dp, top = 16.dp, extraBottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Shown before the songs are loaded: the cover flying from the album list needs a place to land.
            item(key = "header") { AlbumHeader() }
            when (state) {
                is ScreenContentState.Loading -> item(key = "loading") {
                    ProgressIndicator(Modifier.fillParentMaxWidth().fillParentMaxHeight(0.5f), ProgressIndicatorSize.LARGE)
                }

                is ScreenContentState.Error -> item(key = "error") {
                    Box(Modifier.fillParentMaxWidth().fillParentMaxHeight(0.5f)) {
                        ErrorScreen(retryAction = component::retry)
                    }
                }

                is ScreenContentState.Content -> songs(state.value, favoriteIds)
            }
        }
    }

    @Composable
    private fun AlbumHeader() {
        val album = component.album
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverThumbnail(
                model = albumArtProvider.albumArtUri(album.id),
                // Relative corners: at the size of a list row they match the thumbnail the cover flies from.
                modifier = Modifier.sharedCover(album.id).clip(RoundedCornerShape(percent = 15)),
                size = 136.dp,
                cornerRadius = 0.dp,
            )
            Column(
                modifier = Modifier.padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (album.years.isNotBlank()) {
                    Text(
                        text = stringResource(Res.string.catalog_album_years, album.years),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(Res.string.catalog_album_songs_count, album.songCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    private fun LazyListScope.songs(songs: List<Song>, favoriteIds: Set<Song.Id>) {
        songs.forEach { song ->
            item {
                val playAction = PopupAction(stringResource(Res.string.action_play)) {
                    component.onPlaySongClicked(song)
                }
                val addToQueueAction = PopupAction(stringResource(Res.string.action_add_to_queue)) {
                    component.onAddSongClicked(song)
                }
                CardWithPopup(
                    modifier = Modifier.animateItem(placementSpec = null, fadeOutSpec = null),
                    title = "${song.index} - ${song.name}",
                    onCardClicked = { },
                    cardClickPopupActions = listOf(playAction, addToQueueAction),
                    popupActions = listOf(
                        playAction,
                        addToQueueAction,
                        PopupAction(stringResource(Res.string.action_add_to_playlist)) {
                            component.onAddSongToPlaylistClicked(song)
                        },
                        PopupAction(stringResource(Res.string.action_delete)) { component.onRemoveSongClicked(song) },
                    ),
                    descriptions = listOf(
                        stringResource(Res.string.catalog_track_meta, song.artist, song.album)
                    ),
                    leadingContent = {
                        CoverThumbnail(model = albumArtProvider.albumArtUri(song.albumId))
                    },
                    trailingContent = {
                        FavoriteHeartButton(
                            isFavorite = song.id in favoriteIds,
                            onClick = { component.onToggleFavorite(song) },
                        )
                    },
                )
            }
        }
    }
}
