package by.tigre.media.platform.playback

/** Follows the low frequencies of the music for the visuals. */
interface BassPulse {
    /**
     * Strength of the bass that is heard right now, 0..1 relative to the recent loudest one.
     * Meant to be read every frame: the sound is analysed only while somebody keeps asking.
     */
    fun level(): Float
}
