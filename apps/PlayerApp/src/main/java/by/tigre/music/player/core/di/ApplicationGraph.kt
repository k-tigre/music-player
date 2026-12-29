package by.tigre.music.player.core.di

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import by.tigre.music.player.BuildConfig
import by.tigre.music.player.core.data.catalog.di.AndroidCatalogModule
import by.tigre.music.player.core.data.catalog.di.CatalogModule
import by.tigre.media.platform.billing.AndroidBillingService
import by.tigre.media.platform.entitlements.AppSku
import by.tigre.media.platform.entitlements.EntitlementsRepository
import by.tigre.media.platform.entitlements.Feature
import by.tigre.media.platform.entitlements.PlayEntitlementsRepository
import by.tigre.media.platform.playback.di.AndroidBasePlaybackModule
import by.tigre.media.platform.playback.eq.EqProfileController
import by.tigre.media.platform.playback.eq.MutableEqContentKeyProvider
import by.tigre.media.platform.player.eq.bindEqProfileAnalytics
import by.tigre.music.player.core.data.playback.di.PlaybackModule
import by.tigre.music.player.core.data.storage.playback_queue.di.AndroidPlaybackQueueModule
import by.tigre.music.player.core.data.storage.playback_queue.di.PlaybackQueueModule
import by.tigre.media.platform.inappreview.InAppReviewController
import by.tigre.media.platform.inappreview.InAppReviewPrompt
import by.tigre.media.platform.inappreview.InAppReviewStore
import by.tigre.media.platform.inappreview.PlayInAppReviewLauncher
import by.tigre.media.platform.playback.PlaybackPlayer
import by.tigre.media.platform.preferences.Preferences
import by.tigre.media.platform.preferences.ThemePreferencesStorage
import by.tigre.media.platform.preferences.di.AndroidPreferencesModule
import by.tigre.music.player.platform.PlayerSettings
import by.tigre.music.player.platform.PlayerSettingsImpl
import by.tigre.music.player.platform.ThemeSettingsStore
import by.tigre.music.player.settings.InAppReviewConfigRepository
import by.tigre.music.player.car.MusicCarMediaLibrary
import by.tigre.media.platform.background.car.CarMediaLibrary
import by.tigre.media.platform.background.di.PlayerBackgroundDependency
import by.tigre.media.platform.player.component.BasePlaybackController
import by.tigre.media.platform.player.component.PlayerItem
import by.tigre.music.player.core.presentation.catalog.di.CatalogDependency
import by.tigre.media.platform.player.di.PlayerDependency
import by.tigre.media.platform.player.component.RepeatMode
import by.tigre.music.player.core.data.storage.playback_queue.PlaybackQueueStorage
import by.tigre.music.player.presentation.root.di.RootDependency
import by.tigre.music.player.core.presentation.playlist.current.di.CurrentQueueDependency
import by.tigre.music.player.core.data.favorites.di.FavoritesModule
import by.tigre.music.player.core.presentation.favorites.di.FavoritesDependency
import by.tigre.music.player.core.data.playlist.di.PlaylistModule
import by.tigre.music.player.core.presentation.playlist.library.di.PlaylistsDependency
import by.tigre.media.platform.tools.analytics.common.CommonEvents
import by.tigre.media.platform.tools.analytics.music.MusicAnalyticsModule
import by.tigre.media.platform.tools.analytics.music.MusicEvents
import by.tigre.media.platform.tools.coroutines.CoroutineModule
import by.tigre.music.player.core.data.playback.ActivePlaybackSource
import by.tigre.music.player.R
import com.google.android.gms.tasks.Tasks
import com.google.firebase.installations.FirebaseInstallations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ApplicationGraph(
    val appContext: Context,
    private val coroutineScope: kotlinx.coroutines.CoroutineScope,
    playbackModule: PlaybackModule,
    playbackQueueModule: PlaybackQueueModule,
    catalogModule: CatalogModule,
    analyticsModule: MusicAnalyticsModule,
    private val preferences: Preferences,
    val billingService: AndroidBillingService,
    override val entitlementsRepository: EntitlementsRepository,
    private val inAppReviewPrompt: InAppReviewPrompt,
) : CatalogDependency,
    PlayerDependency,
    PlayerBackgroundDependency,
    CurrentQueueDependency,
    PlaylistsDependency,
    FavoritesDependency,
    PlaylistModule,
    FavoritesModule,
    RootDependency,
    MusicAnalyticsModule by analyticsModule,
    PlaybackModule by playbackModule,
    PlaybackQueueModule by playbackQueueModule,
    CatalogModule by catalogModule {

    private val _paywallRequests = MutableSharedFlow<PaywallRequest>(extraBufferCapacity = 1)
    val paywallRequests = _paywallRequests.asSharedFlow()

    private val _billingMessages = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val billingMessages = _billingMessages.asSharedFlow()

    private val _tipsCount = MutableStateFlow(preferences.loadInt(TIPS_COUNT_KEY, 0))
    override val tipsCount: StateFlow<Int> = _tipsCount.asStateFlow()

    private val playlistModule = PlaylistModule.Impl(playbackQueueModule, catalogModule)
    private val favoritesModule = FavoritesModule.Impl(playbackQueueModule, catalogModule)

    override val playlistRepository
        get() = playlistModule.playlistRepository

    override val favoritesRepository
        get() = favoritesModule.favoritesRepository

    override val addToPlaylistCoordinator
        get() = playlistModule.addToPlaylistCoordinator

    override val appPlaybackVolume = playbackModule.appPlaybackVolume

    override val bassPulse = playbackModule.bassPulse

    override val eqProfileController = playbackModule.eqProfileController
    override val eqProfileRepository = playbackModule.eqProfileRepository

    fun maybeLaunchInAppReview(activity: android.app.Activity) {
        inAppReviewPrompt.maybeLaunch(activity)
    }

    override fun hasEqDeviceProfilesAccess(): Boolean =
        entitlementsRepository.has(Feature.EqDeviceProfiles)

    override fun requestEqDeviceProfilesPaywall() {
        requestPaywall(Feature.EqDeviceProfiles, source = "equalizer_autosave")
    }

    override fun requestPaywall(
        feature: Feature,
        source: String,
        initialSection: PaywallSection,
    ) {
        if (source != "settings") {
            eventAnalytics.trackEvent(
                CommonEvents.Action.FeatureGateBlocked(
                    feature = feature.name,
                    reason = "requires_purchase",
                    source = source,
                ),
            )
        }
        _paywallRequests.tryEmit(PaywallRequest(feature, source, initialSection))
    }

    override fun requestUpgrade() =
        requestPaywall(Feature.Equalizer, source = "settings", initialSection = PaywallSection.Plans)

    override fun requestTips() = requestPaywall(
        feature = Feature.Equalizer,
        source = "settings",
        initialSection = PaywallSection.Tips,
    )

    override fun restorePurchases() {
        coroutineScope.launch {
            runCatching { entitlementsRepository.restore() }
                .onSuccess {
                    eventAnalytics.trackEvent(CommonEvents.Action.PurchaseRestored)
                    _billingMessages.tryEmit(R.string.billing_restore_complete)
                }
                .onFailure {
                    _billingMessages.tryEmit(R.string.billing_restore_failed)
                }
        }
    }

    override val appVersionName: String = BuildConfig.VERSION_NAME

    override fun copyInstallationIdToClipboard() {
        coroutineScope.launch {
            val id = runCatching {
                withContext(Dispatchers.IO) {
                    Tasks.await(FirebaseInstallations.getInstance().id, 5, TimeUnit.SECONDS)
                }
            }.getOrNull()
            if (id.isNullOrBlank()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        R.string.installation_id_copy_failed,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                return@launch
            }
            withContext(Dispatchers.Main) {
                val clipboard =
                    appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("installation_id", id))
                Toast.makeText(
                    appContext,
                    R.string.installation_id_copied,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun recordTip() {
        val updatedCount = _tipsCount.value + 1
        preferences.saveInt(TIPS_COUNT_KEY, updatedCount)
        _tipsCount.value = updatedCount
    }

    fun showBillingMessage(messageRes: Int) {
        _billingMessages.tryEmit(messageRes)
    }

    override val playerSettings: PlayerSettings by lazy {
        PlayerSettingsImpl(appContext, preferences)
    }

    override val themeSettingsStore: ThemeSettingsStore by lazy {
        ThemeSettingsStore(ThemePreferencesStorage(preferences))
    }

    override val carMediaLibrary: CarMediaLibrary by lazy {
        MusicCarMediaLibrary(
            context = appContext,
            catalog = catalogSource,
            playback = playbackController,
        )
    }

    override val basePlaybackController: BasePlaybackController by lazy {
        val controller = playbackController
        object : BasePlaybackController {
            override val player = controller.player
            override val currentItem = combine(
                controller.nowPlayingOverlay,
                controller.currentItem,
                controller.interruption,
            ) { overlay, song, interruption ->
                when {
                    overlay != null -> PlayerItem(
                        title = overlay.title,
                        subtitle = overlay.sourceLabel ?: "",
                        isExternal = true,
                        canReturnToQueue = interruption != null,
                        motionKey = "overlay:${overlay.title}",
                    )

                    song != null -> PlayerItem(
                        title = song.name,
                        subtitle = "${song.artist}/${song.album}",
                        artist = song.artist,
                        album = song.album,
                        coverUri = albumArtProvider.albumArtUri(song.albumId),
                        motionKey = song.id,
                    )

                    else -> null
                }
            }
            override val shuffleEnabled = controller.shuffleEnabled
            override val repeatMode = controller.repeatMode.map { it.toUiRepeatMode() }

            // List order: with shuffle on the guess may miss, then the cover is just loaded on demand.
            override val nearbyCovers = controller.currentQueue.map { queue ->
                val playing = queue.indexOfFirst { it.isPlaying }
                if (playing < 0) {
                    emptyList()
                } else {
                    listOf(playing + 1, playing - 1, playing + 2)
                        .mapNotNull { queue.getOrNull(it) }
                        .mapNotNull { albumArtProvider.albumArtUri(it.song.albumId) }
                        .distinct()
                }
            }
            override fun playNext() {
                if (controller.activePlaybackSource.value is ActivePlaybackSource.Overlay) {
                    eventAnalytics.trackEvent(
                        MusicEvents.Action.ExternalAudioOverlayEnded(MusicEvents.OverlayEndReason.Next)
                    )
                }
                controller.playNext()
            }
            override fun playPrev() = controller.playPrev()
            override fun pause() = controller.pause()
            override fun resume() = controller.resume()
            override fun stop() = controller.stop()
            override fun toggleShuffle() = controller.toggleShuffle()
            override fun cycleRepeat() = controller.cycleRepeat()
            override fun resumeInterruptedSession() {
                if (controller.interruption.value != null) {
                    eventAnalytics.trackEvent(
                        MusicEvents.Action.ExternalAudioOverlayEnded(MusicEvents.OverlayEndReason.ReturnButton)
                    )
                }
                controller.resumeInterruptedSession()
            }
        }
    }

    private fun PlaybackQueueStorage.RepeatMode.toUiRepeatMode(): RepeatMode = when (this) {
        PlaybackQueueStorage.RepeatMode.Off -> RepeatMode.Off
        PlaybackQueueStorage.RepeatMode.All -> RepeatMode.All
        PlaybackQueueStorage.RepeatMode.One -> RepeatMode.One
    }

    companion object {
        fun create(
            context: Context,
            analyticsModule: MusicAnalyticsModule,
        ): ApplicationGraph {
            val preferencesModule = AndroidPreferencesModule(context)
            val catalogModule = AndroidCatalogModule(context, preferencesModule.preferences)
            val coroutineModule = CoroutineModule.Impl()
            val playbackQueueModule = AndroidPlaybackQueueModule(context, coroutineModule, preferencesModule)
            val eqContentKeys = MutableEqContentKeyProvider()
            val basePlaybackModule =
                AndroidBasePlaybackModule(
                    context,
                    coroutineModule,
                    preferencesModule.preferences,
                    contentKeyProvider = eqContentKeys,
                    maxAutoProfiles = EqProfileController.MAX_AUTO_MUSIC,
                    withBassPulse = true,
                )
            // Start EQ profile apply.
            basePlaybackModule.eqProfileController
            val playbackModule =
                PlaybackModule.Impl(coroutineModule, playbackQueueModule, catalogModule, basePlaybackModule)

            val billingService = AndroidBillingService(context.applicationContext)
            val entitlementsRepository = PlayEntitlementsRepository(
                context = context.applicationContext,
                billing = billingService,
                app = AppSku.Music,
            )
            val inAppReviewConfigRepository = InAppReviewConfigRepository(coroutineModule.scope)
            val inAppReviewPrompt = InAppReviewPrompt(
                controller = InAppReviewController(InAppReviewStore(preferencesModule.preferences)),
                launcher = PlayInAppReviewLauncher(),
                scope = coroutineModule.scope,
                isRcEnabled = inAppReviewConfigRepository::isEnabled,
                onRequested = {
                    analyticsModule.eventAnalytics.trackEvent(CommonEvents.Action.InAppReviewRequested)
                },
            )
            inAppReviewPrompt.onColdStart()
            inAppReviewPrompt.bindIsPlaying(
                playbackModule.playbackController.player.state.map { it == PlaybackPlayer.State.Playing },
            )
            val graph = ApplicationGraph(
                appContext = context.applicationContext,
                coroutineScope = coroutineModule.scope,
                playbackModule = playbackModule,
                playbackQueueModule = playbackQueueModule,
                catalogModule = catalogModule,
                analyticsModule = analyticsModule,
                preferences = preferencesModule.preferences,
                billingService = billingService,
                entitlementsRepository = entitlementsRepository,
                inAppReviewPrompt = inAppReviewPrompt,
            )
            coroutineModule.scope.bindEqProfileAnalytics(
                controller = basePlaybackModule.eqProfileController,
                analytics = graph.eventAnalytics,
            )
            coroutineModule.scope.launch {
                playbackModule.playbackController.currentItem.collect { song ->
                    if (song == null) {
                        eqContentKeys.clear()
                    } else {
                        eqContentKeys.setMusic(
                            artistId = song.artistId.value,
                            albumId = song.albumId.value,
                        )
                    }
                }
            }
            coroutineModule.scope.launch {
                var previousTier = entitlementsRepository.tier.value
                entitlementsRepository.tier
                    .drop(1)
                    .collect { tier ->
                        if (tier != previousTier) {
                            graph.eventAnalytics.trackEvent(
                                CommonEvents.Action.SubscriptionTierChanged(
                                    from = previousTier.name,
                                    to = tier.name,
                                ),
                            )
                            previousTier = tier
                        }
                    }
            }
            coroutineModule.scope.launch {
                billingService.start()
                entitlementsRepository.refresh()
            }
            return graph
        }

        private const val TIPS_COUNT_KEY = "tips_count"
    }
}
