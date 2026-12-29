package by.tigre.media.platform.playback.impl

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Turns PCM into a smooth bass level with a timestamp for each [WindowMillis] of sound.
 * The sound arrives ahead of the speaker, so levels wait here until their moment is heard.
 *
 * Not thread-safe.
 */
internal class BassTimeline {
    private val times = LongArray(Capacity)
    private val levels = FloatArray(Capacity)
    private var written = 0L

    private var sampleRate = 0
    private var windowFrames = 1
    private var smoothing = 0f

    private var lowPass1 = 0f
    private var lowPass2 = 0f
    private var energy = 0f
    private var frames = 0
    private var peak = MinPeak
    private var average = 0f
    private var level = 0f

    /** Adds the first [count] samples of [mono], -1..1 each. They start at [startUs]. */
    fun append(startUs: Long, sampleRate: Int, mono: FloatArray, count: Int) {
        configure(sampleRate)
        for (index in 0 until count) {
            lowPass1 += (mono[index] - lowPass1) * smoothing
            lowPass2 += (lowPass1 - lowPass2) * smoothing
            energy += lowPass2 * lowPass2
            if (++frames >= windowFrames) closeWindow(endUs = startUs + (index + 1) * 1_000_000L / sampleRate)
        }
    }

    /** 0 when there is no sound analysed around [timeUs]. */
    fun levelAt(timeUs: Long): Float {
        val oldest = (written - Capacity).coerceAtLeast(0)
        var low = oldest
        var high = written
        while (low < high) {
            val middle = (low + high) / 2
            if (times[slot(middle)] < timeUs) low = middle + 1 else high = middle
        }
        if (low == oldest || low == written) return 0f
        val before = slot(low - 1)
        val after = slot(low)
        val gap = times[after] - times[before]
        if (gap > MaxGapUs) return 0f
        val fraction = (timeUs - times[before]).toFloat() / gap
        return levels[before] + (levels[after] - levels[before]) * fraction
    }

    fun clear() {
        written = 0
        average = 0f
        level = 0f
        resetFilter()
    }

    private fun configure(rate: Int) {
        if (rate == sampleRate) return
        sampleRate = rate
        windowFrames = (rate * WindowMillis / 1000).coerceAtLeast(1)
        smoothing = 1f - exp(-2f * PI.toFloat() * CutoffHz / rate)
        resetFilter()
    }

    private fun closeWindow(endUs: Long) {
        val loudness = sqrt(energy / frames)
        energy = 0f
        frames = 0
        // A broken float sample would stay in the filter forever.
        if (!loudness.isFinite()) return resetFilter()

        peak = maxOf(loudness, peak * PeakDecay, MinPeak)
        val relative = loudness / peak
        average += (relative - average) * Average
        // In a dense rhythm the bass is always loud, so a hit is seen by how much it stands out.
        val hit = (relative - average).coerceAtLeast(0f)
        val target = (relative.pow(Contrast) * LoudnessShare + hit * HitGain).coerceAtMost(1f)
        level += (target - level) * if (target > level) Attack else Release
        // The search needs growing times.
        if (written > 0 && endUs <= times[slot(written - 1)]) written = 0
        times[slot(written)] = endUs
        levels[slot(written)] = level
        written++
    }

    private fun resetFilter() {
        lowPass1 = 0f
        lowPass2 = 0f
        energy = 0f
        frames = 0
    }

    private fun slot(index: Long): Int = (index % Capacity).toInt()

    private companion object {
        const val WindowMillis = 10
        const val CutoffHz = 120f

        /** About ten seconds, far more than the audio output ever buffers. */
        const val Capacity = 1024
        const val MaxGapUs = 100_000L

        /** Silence and hiss must not be stretched to the full range. */
        const val MinPeak = 0.02f

        /** The loudest bass is forgotten by half in about 8 seconds. */
        val PeakDecay = 0.5f.pow(WindowMillis / 8_000f)
        const val Contrast = 1.5f
        const val LoudnessShare = 0.35f
        const val HitGain = 2f

        /** Per window: rises in about 30 ms, falls in about 150 ms, the average follows in about a second. */
        val Attack = 1f - exp(-WindowMillis / 30f)
        val Release = 1f - exp(-WindowMillis / 150f)
        val Average = 1f - exp(-WindowMillis / 1000f)
    }
}
