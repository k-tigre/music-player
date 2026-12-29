package by.tigre.media.platform.playback.impl

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BassTimelineTest {
    private val timeline = BassTimeline()

    @Test
    fun `bass is strong and treble is not`() {
        timeline.append(startUs = 0, tone(hz = 60f, seconds = 1f))
        assertTrue(timeline.levelAt(900_000) > 0.8f, "bass ${timeline.levelAt(900_000)}")

        timeline.clear()
        // The peak still remembers the bass above.
        timeline.append(startUs = 0, tone(hz = 3_000f, seconds = 1f))
        assertTrue(timeline.levelAt(900_000) < 0.05f, "treble ${timeline.levelAt(900_000)}")
    }

    @Test
    fun `a beat rises at its own time and fades after it`() {
        val sound = FloatArray(Rate * 2)
        tone(hz = 60f, seconds = 0.1f).copyInto(sound, destinationOffset = Rate)
        timeline.append(startUs = 5_000_000, sound)

        assertTrue(timeline.levelAt(5_980_000) < 0.05f)
        val beat = timeline.levelAt(6_100_000)
        assertTrue(beat > 0.7f, "beat $beat")
        val fading = timeline.levelAt(6_300_000)
        assertTrue(fading > 0.1f && fading < beat, "fading $fading")
        assertTrue(timeline.levelAt(6_990_000) < 0.1f)
    }

    @Test
    fun `quiet hiss stays quiet`() {
        timeline.append(startUs = 0, tone(hz = 60f, seconds = 1f, volume = 0.002f))
        assertTrue(timeline.levelAt(900_000) < 0.1f)
    }

    @Test
    fun `buffer borders do not matter`() {
        val sound = tone(hz = 60f, seconds = 1f)
        timeline.append(startUs = 0, sound)
        val whole = timeline.levelAt(500_000)

        val split = BassTimeline()
        val size = 1_000
        sound.toList().chunked(size).forEachIndexed { index, part ->
            split.append(startUs = index * size * 1_000_000L / Rate, part.toFloatArray())
        }
        assertEquals(whole, split.levelAt(500_000), absoluteTolerance = 0.01f)
    }

    @Test
    fun `nothing is known outside of the analysed sound`() {
        assertEquals(0f, timeline.levelAt(0))
        timeline.append(startUs = 1_000_000, tone(hz = 60f, seconds = 0.5f))
        timeline.append(startUs = 9_000_000, tone(hz = 60f, seconds = 0.5f))
        assertEquals(0f, timeline.levelAt(500_000))
        assertEquals(0f, timeline.levelAt(5_000_000))
        assertEquals(0f, timeline.levelAt(20_000_000))
        assertTrue(timeline.levelAt(1_400_000) > 0.5f)
        assertTrue(timeline.levelAt(9_400_000) > 0.5f)
    }

    @Test
    fun `old sound is dropped and the new one is still found`() {
        timeline.append(startUs = 0, tone(hz = 60f, seconds = 30f))
        assertEquals(0f, timeline.levelAt(1_000_000))
        assertTrue(timeline.levelAt(29_500_000) > 0.3f)
    }

    @Test
    fun `hits stay visible in a dense rhythm`() {
        val sound = FloatArray(Rate * 6)
        val hit = tone(hz = 60f, seconds = 0.08f)
        for (start in 0 until sound.size - hit.size step Rate / 5) hit.copyInto(sound, start)
        timeline.append(startUs = 0, sound)

        val levels = (4_000_000L until 5_000_000L step 10_000).map(timeline::levelAt)
        assertTrue(levels.max() - levels.min() > 0.3f, "from ${levels.min()} to ${levels.max()}")
    }

    @Test
    fun `steady bass settles below a hit`() {
        timeline.append(startUs = 0, tone(hz = 60f, seconds = 8f))
        assertTrue(timeline.levelAt(7_500_000) in 0.2f..0.5f, "steady ${timeline.levelAt(7_500_000)}")
    }

    private fun BassTimeline.append(startUs: Long, sound: FloatArray) =
        append(startUs, Rate, sound, sound.size)

    private fun tone(hz: Float, seconds: Float, volume: Float = 0.5f) = FloatArray((Rate * seconds).toInt()) {
        volume * sin(2 * PI * hz * it / Rate).toFloat()
    }

    private companion object {
        const val Rate = 44_100
    }
}
