package by.tigre.media.platform.playback.impl

import android.content.Context
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import by.tigre.logger.Log
import by.tigre.media.platform.playback.AndroidPlaybackPlayer
import by.tigre.media.platform.playback.MediaItemWrapper
import by.tigre.media.platform.playback.PlaybackPlayer
import by.tigre.media.platform.playback.PlaybackSpeed
import by.tigre.media.platform.tools.coroutines.CoreScope
import by.tigre.media.platform.tools.coroutines.extensions.tickerFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

internal class PlaybackPlayerImpl(
    private val context: Context,
    scope: CoreScope,
    private val bassPulse: AndroidBassPulse? = null,
) : AndroidPlaybackPlayer {
    override val state = MutableStateFlow(PlaybackPlayer.State.Idle)
    private val _playbackSpeed = MutableStateFlow(PlaybackSpeed.DEFAULT)
    override val playbackSpeed = _playbackSpeed.asStateFlow()

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    override val progress: Flow<PlaybackPlayer.Progress> by lazy {
        state.map {
            it == PlaybackPlayer.State.Paused ||
                    it == PlaybackPlayer.State.Playing ||
                    it == PlaybackPlayer.State.Ended
        }.distinctUntilChanged()
            .flatMapLatest { withProgress ->
                if (withProgress) {
                    tickerFlow(100.milliseconds)
                        .map {
                            withContext(Dispatchers.Main) {
                                PlaybackPlayer.Progress(player.contentPosition, player.duration)
                            }
                        }
                } else {
                    flowOf(PlaybackPlayer.Progress(0, 0))
                }
            }
            .shareIn(scope, SharingStarted.WhileSubscribed(), replay = 1)
    }
    private val playerStateListener = object : Player.Listener {

        override fun onPlaybackStateChanged(playbackState: Int) {
            handleState(playbackState, player.isPlaying)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            handleState(player.playbackState, isPlaying)
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.i("PlaybackPlayer") { "onPlayerError - $error" }
            if (player.hasNextMediaItem().not()) {
                state.tryEmit(PlaybackPlayer.State.Ended)
            } else {
                player.stop()
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        }

        private fun handleState(@Player.State playbackState: Int, isPlaying: Boolean) {
            state.tryEmit(
                when (playbackState) {
                    Player.STATE_READY -> if (isPlaying) PlaybackPlayer.State.Playing else PlaybackPlayer.State.Paused
                    Player.STATE_BUFFERING -> PlaybackPlayer.State.Playing
                    Player.STATE_IDLE -> PlaybackPlayer.State.Idle
                    Player.STATE_ENDED -> PlaybackPlayer.State.Ended
                    else -> PlaybackPlayer.State.Idle // impossible case
                }
            )
        }
    }

    /**
     * ExoPlayer must be created and configured on the application (main) thread.
     * First access may come from [Dispatchers.Default] (e.g. EQ warm-up / speed restore);
     * without hopping to Main, Builder falls back to the main looper while the initializer
     * still runs on the worker — and [ExoPlayer.getPlaybackParameters] then throws.
     */
    @Volatile
    private var playerInstance: ExoPlayer? = null
    private val playerLock = Any()

    override val player: ExoPlayer
        get() = playerInstance ?: ensurePlayerCreated()

    private fun ensurePlayerCreated(): ExoPlayer {
        playerInstance?.let { return it }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return synchronized(playerLock) {
                playerInstance ?: createPlayer().also { playerInstance = it }
            }
        }
        return runBlocking(Dispatchers.Main) {
            synchronized(playerLock) {
                playerInstance ?: createPlayer().also { playerInstance = it }
            }
        }
    }

    private fun createPlayer(): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        return ExoPlayer.Builder(context, renderersFactory())
            .setLooper(Looper.getMainLooper())
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also {
                it.addListener(playerStateListener)
                it.playbackParameters = it.playbackParameters.withSpeed(_playbackSpeed.value)
            }
    }

    @OptIn(UnstableApi::class)
    private fun renderersFactory(): RenderersFactory {
        val pulse = bassPulse ?: return DefaultRenderersFactory(context)
        return object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean,
            ): AudioSink? = super.buildAudioSink(context, enableFloatOutput, enableAudioOutputPlaybackParams)
                ?.let { BassPulseAudioSink(it, pulse) }
        }
    }

    override suspend fun stop() {
        withContext(Dispatchers.Main) {
            player.playWhenReady = false
            player.stop()
        }
    }

    override suspend fun pause() {
        withContext(Dispatchers.Main) {
            player.playWhenReady = false
        }
    }

    override suspend fun resume() {
        withContext(Dispatchers.Main) {
            player.playWhenReady = true
        }
    }

    override suspend fun currentProgress(): PlaybackPlayer.Progress = withContext(Dispatchers.Main) {
        PlaybackPlayer.Progress(player.contentPosition, player.duration)
    }

    override suspend fun seekTo(position: Long) {
        withContext(Dispatchers.Main) {
            player.seekTo(position)
        }
    }

    override suspend fun setMediaItem(item: MediaItemWrapper, position: Long) {
        withContext(Dispatchers.Main) {
            player.setMediaItem(
                MediaItem.Builder()
                    .setUri(item.uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setArtist(item.artist)
                            .setAlbumTitle(item.albumTitle)
                            .setTitle(item.title)
                            .build()
                    )
                    .build(),
                position
            )
            player.prepare()
        }
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        val normalized = PlaybackSpeed.coerce(speed)
        _playbackSpeed.value = normalized
        withContext(Dispatchers.Main) {
            player.playbackParameters = player.playbackParameters.withSpeed(normalized)
        }
    }
}
