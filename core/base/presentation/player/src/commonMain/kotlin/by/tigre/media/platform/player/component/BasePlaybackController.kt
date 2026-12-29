package by.tigre.media.platform.player.component

import by.tigre.media.platform.playback.PlaybackPlayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface BasePlaybackController {
    val player: PlaybackPlayer
    val currentItem: Flow<PlayerItem?>
    val shuffleEnabled: Flow<Boolean>
    val repeatMode: Flow<RepeatMode>

    /** Covers of the tracks next to the current one, decoded ahead so that skipping has something to show. */
    val nearbyCovers: Flow<List<Any>> get() = emptyFlow()

    fun playNext()
    fun playPrev()
    fun playNextRemote() = playNext()
    fun playPrevRemote() = playPrev()
    fun pause()
    fun resume()
    fun stop()
    fun toggleShuffle()
    fun cycleRepeat()
    fun resumeInterruptedSession() = Unit

    /** Called when the user releases the seek slider; [positionMs] is the intended time in the current item. */
    fun onSeekPositionCommitted(positionMs: Long) = Unit

    /**
     * Relative seek (e.g. ±15s). Return true if the controller handled cross-item seeking;
     * false to fall back to seeking within the current media item only.
     */
    fun seekBy(deltaMs: Long): Boolean = false
}
