package by.tigre.music.player.core.data.playback.di

import by.tigre.music.player.core.data.catalog.di.CatalogModule
import by.tigre.media.platform.playback.AppPlaybackVolume
import by.tigre.media.platform.playback.BassPulse
import by.tigre.music.player.core.data.playback.PlaybackController
import by.tigre.media.platform.playback.PlaybackEqualizer
import by.tigre.media.platform.playback.PlaybackPlayer
import by.tigre.media.platform.playback.di.BasePlaybackModule
import by.tigre.music.player.core.data.playback.impl.PlaybackControllerImpl
import by.tigre.music.player.core.data.storage.playback_queue.di.PlaybackQueueModule
import by.tigre.media.platform.tools.coroutines.CoroutineModule

interface PlaybackModule {

    val playbackController: PlaybackController
    val playbackPlayer: PlaybackPlayer
    val playbackEqualizer: PlaybackEqualizer
    val appPlaybackVolume: AppPlaybackVolume?
    val bassPulse: BassPulse?
    val eqProfileController: by.tigre.media.platform.playback.eq.EqProfileController
    val eqProfileRepository: by.tigre.media.platform.playback.eq.EqProfileRepository

    class Impl(
        coroutineModule: CoroutineModule,
        playbackQueueModule: PlaybackQueueModule,
        catalogModule: CatalogModule,
        basePlaybackModule: BasePlaybackModule
    ) : PlaybackModule {
        override val playbackController: PlaybackController by lazy {
            PlaybackControllerImpl(
                scope = coroutineModule.scope,
                storage = playbackQueueModule.playbackQueueStorage,
                player = playbackPlayer,
                catalog = catalogModule.catalogSource
            )
        }

        override val playbackPlayer: PlaybackPlayer = basePlaybackModule.playbackPlayer

        override val playbackEqualizer: PlaybackEqualizer = basePlaybackModule.playbackEqualizer

        override val appPlaybackVolume: AppPlaybackVolume? = basePlaybackModule.appPlaybackVolume

        override val bassPulse: BassPulse? = basePlaybackModule.bassPulse

        override val eqProfileController = basePlaybackModule.eqProfileController

        override val eqProfileRepository = basePlaybackModule.eqProfileRepository
    }
}
