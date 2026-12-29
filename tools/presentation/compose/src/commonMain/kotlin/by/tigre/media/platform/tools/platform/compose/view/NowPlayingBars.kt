package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.sin

private val BarSpeeds = floatArrayOf(6.1f, 8.3f, 5.2f, 7.4f)
private val BarPhases = floatArrayOf(0.4f, 2.1f, 3.9f, 5.3f)
private const val RestHeight = 0.22f

/** Equalizer bars of the current track: they dance while it plays and lie down on pause. */
@Composable
fun NowPlayingBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val amplitude by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(MotionDuration.MediaMillis),
        label = "nowPlayingAmplitude",
    )
    var seconds by remember { mutableFloatStateOf(0f) }
    val isStatic = LocalInspectionMode.current
    LaunchedEffect(isPlaying, isStatic) {
        // Endless movement is the first thing to drop when animations are turned off in the system.
        val isMotionOff = currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f
        if (!isPlaying || isStatic || isMotionOff) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                seconds += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }
    Canvas(modifier) {
        val step = size.width / (BarSpeeds.size * 2 - 1)
        BarSpeeds.forEachIndexed { index, speed ->
            val wave = 0.5f + 0.5f * sin(seconds * speed + BarPhases[index])
            val height = size.height * (RestHeight + (1f - RestHeight) * wave * amplitude)
            drawRoundRect(
                color = color,
                topLeft = Offset(step * index * 2, size.height - height),
                size = Size(step, height),
                cornerRadius = CornerRadius(step / 2),
            )
        }
    }
}
