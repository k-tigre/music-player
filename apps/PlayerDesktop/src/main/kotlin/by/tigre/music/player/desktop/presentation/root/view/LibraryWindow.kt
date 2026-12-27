package by.tigre.music.player.desktop.presentation.root.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import by.tigre.music.player.core.data.playlist.AddToPlaylistCoordinator
import by.tigre.music.player.core.data.playlist.PlaylistRepository
import by.tigre.music.player.core.presentation.catalog.di.CatalogViewProvider
import by.tigre.music.player.core.presentation.playlist.current.di.CurrentQueueViewProvider
import by.tigre.music.player.core.presentation.favorites.di.FavoritesViewProvider
import by.tigre.music.player.core.presentation.playlist.library.di.PlaylistsViewProvider
import by.tigre.music.player.core.presentation.playlist.library.view.AddToPlaylistBottomSheet
import by.tigre.music.player.desktop.presentation.root.component.Root
import by.tigre.music.player.desktop.presentation.root.view.component.DesktopTab
import by.tigre.music.player.desktop.presentation.root.view.component.DesktopTitleBar
import by.tigre.music.player.desktop.presentation.theme.DesktopBorder
import by.tigre.music.player.desktop.presentation.theme.DesktopGreen
import by.tigre.music.player.desktop.presentation.theme.DesktopSubText
import by.tigre.music.player.desktop.presentation.theme.DesktopTabBg
import by.tigre.music.player.desktop.resources.Res
import by.tigre.music.player.desktop.resources.desktop_tab_library
import by.tigre.music.player.desktop.resources.desktop_tab_playlists
import by.tigre.music.player.desktop.resources.desktop_tab_queue
import by.tigre.music.player.desktop.resources.desktop_window_title_library
import by.tigre.media.platform.tools.platform.compose.resources.Res as ToolsRes
import by.tigre.media.platform.tools.platform.compose.resources.cd_add_music_folder
import by.tigre.music.player.core.presentation.playlist.library.resources.Res as PlaylistRes
import by.tigre.music.player.core.presentation.favorites.resources.Res as FavoritesRes
import by.tigre.music.player.core.presentation.favorites.resources.desktop_tab_favorites
import by.tigre.music.player.core.presentation.playlist.library.resources.add_to_playlist_added_snackbar
import by.tigre.music.player.core.presentation.playlist.library.resources.playlist_name_taken
import by.tigre.media.platform.tools.analytics.music.MusicEventAnalytics
import by.tigre.media.platform.tools.analytics.music.MusicEvents
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import by.tigre.media.platform.tools.platform.compose.view.tabSlideAnimator
import com.arkivanov.decompose.FaultyDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch
import javax.swing.JFileChooser

@OptIn(FaultyDecomposeApi::class)
@Composable
internal fun LibraryWindowContent(
    component: Root,
    catalogViewProvider: CatalogViewProvider,
    currentQueueViewProvider: CurrentQueueViewProvider,
    playlistsViewProvider: PlaylistsViewProvider,
    favoritesViewProvider: FavoritesViewProvider,
    playlistRepository: PlaylistRepository,
    addToPlaylistCoordinator: AddToPlaylistCoordinator,
    eventAnalytics: MusicEventAnalytics,
    windowState: WindowState,
    onClose: () -> Unit,
) {
    // Library title bar moves only itself; capture start pos locally.
    val startPos = remember { floatArrayOf(0f, 0f) }

    val addToPlaylistRequest by addToPlaylistCoordinator.request.collectAsState()
    val playlists by playlistRepository.allPlaylists.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val addToPlaylistAddedMessage = stringResource(PlaylistRes.string.add_to_playlist_added_snackbar)
    val playlistNameTakenMessage = stringResource(PlaylistRes.string.playlist_name_taken)

    val pages = component.pages.subscribeAsState()
    val activePage = pages.value.active.instance
    val activePageIndex = when (activePage) {
        is Root.PageComponentChild.Queue -> 0
        is Root.PageComponentChild.Playlists -> 1
        is Root.PageComponentChild.Favorites -> 2
        is Root.PageComponentChild.Catalog -> 3
    }
    val isScanning by component.isScanning.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Custom title bar (draggable) ─────────────────────────────────────
            DesktopTitleBar(
                title = stringResource(Res.string.desktop_window_title_library),
                onDragStart = {
                    val pos = windowState.position as? WindowPosition.Absolute
                    startPos[0] = pos?.x?.value ?: 0f
                    startPos[1] = pos?.y?.value ?: 0f
                },
                onDrag = { dx, dy ->
                    windowState.position = WindowPosition.Absolute(
                        x = (startPos[0] + dx).dp,
                        y = (startPos[1] + dy).dp,
                    )
                },
                onClose = onClose,
            )

            // ── Tab bar ──────────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(DesktopTabBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DesktopTab(
                    title = stringResource(Res.string.desktop_tab_queue),
                    selected = activePageIndex == 0,
                    onClick = { component.selectPage(0) }
                )
                DesktopTab(
                    title = stringResource(Res.string.desktop_tab_playlists),
                    selected = activePageIndex == 1,
                    onClick = { component.selectPage(1) }
                )
                DesktopTab(
                    title = stringResource(FavoritesRes.string.desktop_tab_favorites),
                    selected = activePageIndex == 2,
                    onClick = { component.selectPage(2) }
                )
                DesktopTab(
                    title = stringResource(Res.string.desktop_tab_library),
                    selected = activePageIndex == 3,
                    onClick = { component.selectPage(3) }
                )

                Spacer(Modifier.weight(1f))

                if (activePageIndex == 3) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(20.dp),
                            color = DesktopGreen,
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(
                            onClick = {
                                val chooser = JFileChooser()
                                chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                    component.addCatalogFolder(chooser.selectedFile)
                                }
                            },
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = stringResource(ToolsRes.string.cd_add_music_folder),
                                tint = DesktopSubText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = DesktopBorder, thickness = 1.dp)

            // ── Page content ─────────────────────────────────────────────────────
            Children(
                stack = component.pages,
                animation = stackAnimation { child, otherChild, direction ->
                    tabSlideAnimator(
                        childIndex = desktopPageIndex(child.instance),
                        otherIndex = desktopPageIndex(otherChild.instance),
                        direction = direction,
                        durationMillis = MotionDuration.DesktopSiblingMillis,
                    )
                },
            ) {
                when (val child = it.instance) {
                    is Root.PageComponentChild.Catalog ->
                        catalogViewProvider.createRootView(child.component)

                    is Root.PageComponentChild.Playlists ->
                        playlistsViewProvider.createRootView(child.component)

                    is Root.PageComponentChild.Favorites ->
                        favoritesViewProvider.createFavoritesView(child.component)

                    is Root.PageComponentChild.Queue ->
                        currentQueueViewProvider.createCurrentQueueView(child.component)
                }.Draw(Modifier.fillMaxSize())
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))

        AddToPlaylistBottomSheet(
            request = addToPlaylistRequest,
            playlists = playlists,
            onDismiss = addToPlaylistCoordinator::dismiss,
            onSelectPlaylist = { playlistId ->
                val request = addToPlaylistRequest ?: return@AddToPlaylistBottomSheet
                scope.launch {
                    playlistRepository.addSongs(playlistId, request.songIds)
                    eventAnalytics.trackEvent(MusicEvents.Action.PlaylistAddTracks(request.songIds.size))
                    addToPlaylistCoordinator.dismiss()
                    snackbarHostState.showSnackbar(addToPlaylistAddedMessage)
                }
            },
            onCreateAndAdd = { playlistName ->
                val request = addToPlaylistRequest ?: return@AddToPlaylistBottomSheet
                scope.launch {
                    val trimmedName = playlistName.trim()
                    if (trimmedName.isEmpty()) return@launch
                    if (playlistRepository.isNameTaken(trimmedName)) {
                        snackbarHostState.showSnackbar(playlistNameTakenMessage)
                        return@launch
                    }
                    val playlistId = playlistRepository.createPlaylist(trimmedName)
                    playlistRepository.addSongs(playlistId, request.songIds)
                    eventAnalytics.trackEvent(MusicEvents.Action.PlaylistAddTracks(request.songIds.size))
                    addToPlaylistCoordinator.dismiss()
                    snackbarHostState.showSnackbar(addToPlaylistAddedMessage)
                    component.openPlaylistDetail(playlistId)
                }
            },
        )
    }
}

private fun desktopPageIndex(child: Root.PageComponentChild): Int = when (child) {
    is Root.PageComponentChild.Queue -> 0
    is Root.PageComponentChild.Playlists -> 1
    is Root.PageComponentChild.Favorites -> 2
    is Root.PageComponentChild.Catalog -> 3
}
