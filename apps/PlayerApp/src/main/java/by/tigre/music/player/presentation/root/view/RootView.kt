package by.tigre.music.player.presentation.root.view

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.ui.unit.dp
import by.tigre.music.player.R
import by.tigre.music.player.core.data.playlist.AddToPlaylistCoordinator
import by.tigre.music.player.core.data.playlist.PlaylistRepository
import by.tigre.music.player.core.presentation.catalog.di.CatalogViewProvider
import by.tigre.media.platform.player.di.PlayerViewProvider
import by.tigre.media.platform.player.view.PlayerView
import by.tigre.music.player.core.presentation.playlist.current.di.CurrentQueueViewProvider
import by.tigre.music.player.core.presentation.playlist.library.di.PlaylistsViewProvider
import by.tigre.music.player.core.presentation.favorites.di.FavoritesViewProvider
import by.tigre.music.player.core.presentation.favorites.view.MusicPlayerFavoriteTopBar
import by.tigre.music.player.core.data.playback.PlaybackController
import by.tigre.music.player.core.data.favorites.FavoritesRepository
import by.tigre.music.player.core.presentation.playlist.library.view.AddToPlaylistBottomSheet
import by.tigre.music.player.platform.DefaultMusicPlayerRole
import by.tigre.music.player.presentation.root.component.Root
import by.tigre.media.platform.tools.analytics.music.MusicEventAnalytics
import by.tigre.media.platform.tools.analytics.music.MusicEvents
import by.tigre.music.player.presentation.settings.view.SettingsView
import by.tigre.music.player.presentation.paywall.PaywallView
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.BottomBarContainer
import by.tigre.media.platform.tools.platform.compose.view.BottomBarNavigationBarInsets
import by.tigre.media.platform.tools.platform.compose.view.CoverLayer
import by.tigre.media.platform.tools.platform.compose.view.CoverTransitionLayer
import by.tigre.media.platform.tools.platform.compose.view.CoverTransitionLayout
import by.tigre.media.platform.tools.platform.compose.view.LocalBottomBarHeight
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import by.tigre.media.platform.tools.platform.compose.view.SheetLayerRole
import by.tigre.media.platform.tools.platform.compose.view.SheetStackAnimation
import by.tigre.media.platform.tools.platform.compose.view.SheetState
import by.tigre.media.platform.tools.platform.compose.view.tabSlideAnimator
import com.arkivanov.decompose.FaultyDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

@OptIn(FaultyDecomposeApi::class)
class RootView(
    private val component: Root,
    private val catalogViewProvider: CatalogViewProvider,
    private val playerViewProvider: PlayerViewProvider,
    private val currentQueueViewProvider: CurrentQueueViewProvider,
    private val playlistsViewProvider: PlaylistsViewProvider,
    private val favoritesViewProvider: FavoritesViewProvider,
    private val playlistRepository: PlaylistRepository,
    private val favoritesRepository: FavoritesRepository,
    private val playbackController: PlaybackController,
    private val addToPlaylistCoordinator: AddToPlaylistCoordinator,
    private val eventAnalytics: MusicEventAnalytics,
    private val billingMessages: kotlinx.coroutines.flow.Flow<Int>,
    private val eqCarryNotices: kotlinx.coroutines.flow.Flow<*>,
) : ComposableView {

    @OptIn(ExperimentalPermissionsApi::class)
    @Composable
    override fun Draw(modifier: Modifier) {
        val permissionState = rememberPermissionState(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        )

        if (permissionState.status.isGranted) {
            DrawMain()
            DrawDefaultPlayerPrompt()
        } else {
            DrawPermissionsRequest(permissionState)
        }
    }

    @Composable
    private fun DrawMain() {
        val addToPlaylistRequest by addToPlaylistCoordinator.request.collectAsState()
        val playlists by playlistRepository.allPlaylists.collectAsState(initial = emptyList())
        val paywallComponent by component.paywallComponent.collectAsState()
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val addToPlaylistAddedMessage = stringResource(R.string.add_to_playlist_added_snackbar)
        val playlistNameTakenMessage = stringResource(R.string.playlist_name_taken)
        val context = LocalContext.current

        LaunchedEffect(billingMessages) {
            billingMessages.collect { messageRes ->
                snackbarHostState.showSnackbar(context.getString(messageRes))
            }
        }

        val eqCarriedMessage = stringResource(R.string.equalizer_carried_from_previous)
        LaunchedEffect(eqCarryNotices) {
            eqCarryNotices.collect {
                snackbarHostState.showSnackbar(eqCarriedMessage)
            }
        }

        val activeScreen = component.mainComponent.subscribeAsState().value.active.instance
        val playerSheet = remember {
            SheetState(
                onClose = {
                    val screen = component.mainComponent.value.active.instance
                    (screen as? Root.MainComponentChild.Player)?.component?.showQueue()
                },
            )
        }
        CoverTransitionLayout(Modifier.fillMaxSize()) {
            Children(
                stack = component.mainComponent,
                animation = remember { SheetStackAnimation(playerSheet, ::sheetLayerRole) },
            ) {
                CoverTransitionLayer(coverLayer(it.instance, activeScreen, playerSheet.isPeeking)) {
                    when (val child = it.instance) {
                        is Root.MainComponentChild.Main -> DrawPages()
                        is Root.MainComponentChild.Player -> {
                            val playerConfig = PlayerView.Config(
                                emptyScreenAction = {},
                                emptyScreenTitle = stringResource(R.string.player_queue_empty_title),
                                emptyScreenMessage = stringResource(R.string.player_queue_empty_message),
                                emptyScreenActionTitle = stringResource(R.string.player_queue_empty_action),
                                returnToQueueLabel = stringResource(R.string.cd_return_to_queue),
                            )
                            playerViewProvider.createPlayerView(
                                component = child.component,
                                config = playerConfig,
                                topBarContent = {
                                    MusicPlayerFavoriteTopBar(
                                        component = child.component,
                                        playbackController = playbackController,
                                        favoritesRepository = favoritesRepository,
                                        eventAnalytics = eventAnalytics,
                                    )
                                },
                            ).Draw(Modifier.fillMaxSize())
                        }

                        is Root.MainComponentChild.Equalizer ->
                            playerViewProvider.createEqualizerView(child.component).Draw(Modifier.fillMaxSize())

                        is Root.MainComponentChild.Settings ->
                            SettingsView(child.component).Draw(Modifier.fillMaxSize())
                    }
                }
            }
        }

        SnackbarHost(hostState = snackbarHostState)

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
                    if (!component.canCreatePlaylist()) return@launch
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
        paywallComponent?.let { paywall ->
            PaywallView(paywall, paywall.initialSection).Draw(Modifier)
        }
    }

    @Composable
    private fun DrawPages() {
        var bottomBarHeight by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current

        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalBottomBarHeight provides bottomBarHeight) {
                Children(
                    stack = component.pages,
                    animation = stackAnimation { child, otherChild, direction ->
                        tabSlideAnimator(
                            childIndex = pageIndex(child.instance),
                            otherIndex = pageIndex(otherChild.instance),
                            direction = direction,
                        )
                    },
                ) {
                    when (val child = it.instance) {
                        is Root.PageComponentChild.Catalog -> catalogViewProvider.createRootView(child.component)
                        is Root.PageComponentChild.Playlists -> playlistsViewProvider.createRootView(child.component)
                        is Root.PageComponentChild.Favorites -> favoritesViewProvider.createFavoritesView(child.component)
                        is Root.PageComponentChild.Queue -> currentQueueViewProvider.createCurrentQueueView(child.component)
                    }.Draw(Modifier.fillMaxSize())
                }
            }

            BottomBarContainer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { size ->
                        bottomBarHeight = with(density) { size.height.toDp() }
                    },
                applyNavigationBarsPadding = false,
            ) {
                playerViewProvider.createSmallPlayerView(component.playerComponent).Draw(Modifier)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .navigationBarsPadding(),
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0f),
                        tonalElevation = 0.dp,
                        windowInsets = BottomBarNavigationBarInsets,
                    ) {
                    val pages = component.pages.subscribeAsState()

                    NavigationBarItem(
                        selected = pages.value.active.instance is Root.PageComponentChild.Queue,
                        onClick = { component.selectPage(0) },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.QueueMusic,
                                contentDescription = stringResource(R.string.cd_nav_playlist)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_playlist),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        },
                    )

                    NavigationBarItem(
                        selected = pages.value.active.instance is Root.PageComponentChild.Playlists,
                        onClick = { component.selectPage(1) },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.PlaylistPlay,
                                contentDescription = stringResource(R.string.cd_nav_playlists)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_playlists),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        },
                    )

                    NavigationBarItem(
                        selected = pages.value.active.instance is Root.PageComponentChild.Favorites,
                        onClick = { component.selectPage(2) },
                        icon = {
                            Icon(
                                imageVector = if (pages.value.active.instance is Root.PageComponentChild.Favorites) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = stringResource(R.string.cd_nav_favorites)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_favorites),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        },
                    )

                    NavigationBarItem(
                        selected = pages.value.active.instance is Root.PageComponentChild.Catalog,
                        onClick = { component.selectPage(3) },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.LibraryMusic,
                                contentDescription = stringResource(R.string.cd_nav_library)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_library),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        },
                    )
                }
                }
            }
        }
    }

    @Composable
    private fun DrawDefaultPlayerPrompt() {
        val showPrompt by component.showDefaultPlayerPrompt.collectAsState()
        val context = LocalContext.current
        val canRequestRole = remember(context) { DefaultMusicPlayerRole.canRequestRole(context) }

        if (showPrompt) {
            AlertDialog(
                onDismissRequest = component::dismissDefaultPlayerPrompt,
                title = { Text(stringResource(R.string.default_player_title)) },
                text = {
                    Text(
                        stringResource(
                            if (canRequestRole) {
                                R.string.default_player_message_role
                            } else {
                                R.string.default_player_message_manual
                            },
                        ),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            component.confirmDefaultPlayerPrompt()
                            val intent = when {
                                canRequestRole -> DefaultMusicPlayerRole.createRequestIntent(context)
                                else -> DefaultMusicPlayerRole.createOpenDownloadsIntent(context)
                            } ?: DefaultMusicPlayerRole.createAppDetailsIntent(context)
                            context.startActivity(intent)
                        },
                    ) {
                        Text(
                            stringResource(
                                if (canRequestRole) {
                                    R.string.default_player_action_role
                                } else {
                                    R.string.default_player_action_manual
                                },
                            ),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = component::dismissDefaultPlayerPrompt) {
                        Text(stringResource(R.string.button_got_it))
                    }
                },
            )
        }
    }

    @OptIn(ExperimentalPermissionsApi::class)
    @Composable
    private fun DrawPermissionsRequest(permissionState: PermissionState) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                modifier = Modifier.padding(bottom = 24.dp),
                text = stringResource(R.string.permission_audio_rationale)
            )

            Button(onClick = { permissionState.launchPermissionRequest() }) {
                Text(stringResource(R.string.permission_request))
            }
        }
    }
}

private fun isMainPlayerPair(
    child: Root.MainComponentChild,
    other: Root.MainComponentChild,
): Boolean =
    (child is Root.MainComponentChild.Main && other is Root.MainComponentChild.Player) ||
        (child is Root.MainComponentChild.Player && other is Root.MainComponentChild.Main)

private fun sheetLayerRole(screen: Root.MainComponentChild): SheetLayerRole = when (screen) {
    is Root.MainComponentChild.Main -> SheetLayerRole.Base
    is Root.MainComponentChild.Player -> SheetLayerRole.Sheet
    else -> SheetLayerRole.Overlay
}

/** While heading to the equalizer or the settings the cover stays where it is. */
private fun coverLayer(
    screen: Root.MainComponentChild,
    active: Root.MainComponentChild,
    isPlayerPulled: Boolean,
): CoverLayer = when {
    screen === active || !isMainPlayerPair(screen, active) -> CoverLayer.Target
    isPlayerPulled && screen is Root.MainComponentChild.Main -> CoverLayer.Peeking
    else -> CoverLayer.Leaving
}

private fun pageIndex(child: Root.PageComponentChild): Int = when (child) {
    is Root.PageComponentChild.Queue -> 0
    is Root.PageComponentChild.Playlists -> 1
    is Root.PageComponentChild.Favorites -> 2
    is Root.PageComponentChild.Catalog -> 3
}
