package by.tigre.media.platform.playback.impl

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import by.tigre.media.platform.playback.BassPulse
import by.tigre.media.platform.playback.eq.AudioRouteId
import java.nio.ByteBuffer

/** [BassPulse] of the sound going through [BassPulseAudioSink]. Written on the playback thread, read on the main one. */
internal class AndroidBassPulse(private val output: () -> AudioRouteId.Kind) : BassPulse {
    private val lock = Any()
    private val timeline = BassTimeline()
    private var heardUs = 0L
    private var heardAtNanos = 0L
    private var speed = 1f
    private var isRunning = false

    @Volatile
    private var askedAtNanos = System.nanoTime() - IdleNanos

    val isAsked: Boolean get() = System.nanoTime() - askedAtNanos < IdleNanos

    override fun level(): Float {
        val now = System.nanoTime()
        askedAtNanos = now
        val lag = if (output() == AudioRouteId.Kind.Bluetooth) BluetoothLagNanos else 0
        return synchronized(lock) {
            // The position is reported less often than frames are drawn.
            val sinceHeard = if (isRunning) (now - heardAtNanos).coerceIn(0, MaxAheadNanos) else 0
            timeline.levelAt(heardUs + ((sinceHeard - lag) / 1000 * speed).toLong())
        }
    }

    fun onHeard(positionUs: Long, speed: Float) = synchronized(lock) {
        heardUs = positionUs
        heardAtNanos = System.nanoTime()
        this.speed = speed
    }

    fun onRunning(isRunning: Boolean) = synchronized(lock) {
        this.isRunning = isRunning
    }

    fun onFlush() = synchronized(lock) {
        timeline.clear()
    }

    fun onSound(startUs: Long, sampleRate: Int, mono: FloatArray, count: Int) = synchronized(lock) {
        timeline.append(startUs, sampleRate, mono, count)
    }

    private companion object {
        const val IdleNanos = 1_000_000_000L
        const val MaxAheadNanos = 200_000_000L

        /**
         * Bluetooth headphones sound later than the player thinks: the delay they report is rough or missing.
         * Matched by ear, a compromise: one pair needed 0-50 ms, another 100-200 ms.
         */
        const val BluetoothLagNanos = 80_000_000L
    }
}

/**
 * Shows the sound to [pulse] on its way to the speaker and does not change it.
 * The sink is the one place that knows both the time of each buffer and what is heard now, output latency included.
 */
@OptIn(UnstableApi::class)
internal class BassPulseAudioSink(
    sink: AudioSink,
    private val pulse: AndroidBassPulse,
) : ForwardingAudioSink(sink) {
    private var format: Format? = null
    private var lastBufferUs = C.TIME_UNSET
    private var mono = FloatArray(0)

    override fun configure(inputFormat: Format, specifiedBufferSize: Int, outputChannels: IntArray?) {
        super.configure(inputFormat, specifiedBufferSize, outputChannels)
        format = inputFormat.takeIf { it.sampleMimeType == MimeTypes.AUDIO_RAW }
    }

    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        // A buffer comes again until the sink takes all of it.
        if (presentationTimeUs != lastBufferUs) {
            lastBufferUs = presentationTimeUs
            if (pulse.isAsked) analyse(buffer, presentationTimeUs)
        }
        return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long =
        super.getCurrentPositionUs(sourceEnded).also { position ->
            if (position != AudioSink.CURRENT_POSITION_NOT_SET) pulse.onHeard(position, playbackParameters.speed)
        }

    override fun play() {
        super.play()
        pulse.onRunning(true)
    }

    override fun pause() {
        super.pause()
        pulse.onRunning(false)
    }

    override fun flush() {
        super.flush()
        onFlushed()
    }

    override fun reset() {
        super.reset()
        onFlushed()
    }

    private fun onFlushed() {
        lastBufferUs = C.TIME_UNSET
        pulse.onFlush()
    }

    private fun analyse(buffer: ByteBuffer, startUs: Long) {
        val format = format ?: return
        val channels = format.channelCount
        val isFloat = format.pcmEncoding == C.ENCODING_PCM_FLOAT
        // Other encodings are rare, there is just no pulse for them.
        if (!isFloat && format.pcmEncoding != C.ENCODING_PCM_16BIT) return

        val sampleBytes = if (isFloat) Float.SIZE_BYTES else Short.SIZE_BYTES
        val count = buffer.remaining() / (sampleBytes * channels)
        if (mono.size < count) mono = FloatArray(count)
        var offset = buffer.position()
        for (frame in 0 until count) {
            var sum = 0f
            repeat(channels) {
                sum += if (isFloat) buffer.getFloat(offset) else buffer.getShort(offset) / 32_768f
                offset += sampleBytes
            }
            mono[frame] = sum / channels
        }
        pulse.onSound(startUs, format.sampleRate, mono, count)
    }
}
