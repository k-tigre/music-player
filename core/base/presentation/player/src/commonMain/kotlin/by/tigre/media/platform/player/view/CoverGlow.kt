package by.tigre.media.platform.player.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import by.tigre.media.platform.playback.BassPulse
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** How far the light reaches from each side of the cover, relative to its width. */
private const val GlowReach = 0.24f
private const val RestAlpha = 0.3f

/** Even a black cover gives some light. */
private const val GlowContrast = 4f
private const val BeatScale = 0.06f

/** About 30 updates per second: enough for a soft light, while each one redraws the blurred backdrop. */
private const val BeatPauseMillis = 24L

/** Read it only while drawing, it changes every frame. */
@Stable
internal class CoverGlowState {
    /** 0 on pause, 1 while playing. */
    val presence = Animatable(0f)
    var beat by mutableFloatStateOf(0f)
}

/** Null when there is no [pulse] to follow. */
@Composable
internal fun rememberCoverGlow(pulse: BassPulse?, isPlaying: Boolean): CoverGlowState? {
    if (pulse == null || LocalInspectionMode.current) return null
    val glow = remember { CoverGlowState() }
    LaunchedEffect(isPlaying) {
        // The cover may still be flying here from the mini player.
        val delayMillis = if (isPlaying) MotionDuration.PlayerLayerMillis else 0
        glow.presence.animateTo(if (isPlaying) 1f else 0f, tween(MotionDuration.MediaMillis, delayMillis))
    }
    LaunchedEffect(pulse, isPlaying) {
        // Endless movement is the first thing to drop when animations are turned off in the system.
        val isMotionOff = currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f
        if (!isPlaying || isMotionOff) return@LaunchedEffect
        while (true) {
            withFrameNanos { glow.beat = pulse.level() }
            delay(BeatPauseMillis)
        }
    }
    return glow
}

/** Soft light behind a cover of the same size, it spills over the bounds and breathes with the bass. */
@Composable
internal fun CoverGlow(glow: CoverGlowState, coverColor: Color?, visibility: () -> Float, modifier: Modifier = Modifier) {
    val light = remember { glowMask() }
    val source = coverColor ?: MaterialTheme.colorScheme.secondary
    val color by animateColorAsState(
        targetValue = remember(source) { source.readableOn(Color.Black, GlowContrast) },
        animationSpec = tween(MotionDuration.MediaMillis),
        label = "coverGlow",
    )
    Spacer(
        modifier
            .graphicsLayer {
                // The default one draws a translucent layer in a buffer of its own size and cuts the light off.
                compositingStrategy = CompositingStrategy.ModulateAlpha
                val scale = 1f + BeatScale * glow.beat
                scaleX = scale
                scaleY = scale
                alpha = visibility() * glow.presence.value * (RestAlpha + (1f - RestAlpha) * glow.beat)
            }
            .drawBehind {
                val reach = (size.width * GlowReach).roundToInt()
                drawImage(
                    image = light,
                    dstOffset = IntOffset(-reach, -reach),
                    dstSize = IntSize(size.width.roundToInt() + reach * 2, size.height.roundToInt() + reach * 2),
                    colorFilter = ColorFilter.tint(color),
                    // Adds to the backdrop like real light, a regular blend looks like a fog on gray covers.
                    blendMode = BlendMode.Screen,
                )
            }
    )
}

private const val MaskSize = 160

/**
 * Blur does not work below Android 12 and is costly every frame, so the light is a small picture stretched over the cover.
 * Each outline replaces everything inside the previous one.
 */
private fun glowMask(): ImageBitmap {
    val mask = ImageBitmap(MaskSize, MaskSize)
    val cover = MaskSize / (1f + 2 * GlowReach)
    val reach = ((MaskSize - cover) / 2f).roundToInt()
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(mask), Size(MaskSize.toFloat(), MaskSize.toFloat())) {
        for (step in 0..reach) {
            val near = step.toFloat() / reach
            val inset = step.toFloat()
            drawRoundRect(
                color = Color.White.copy(alpha = near * near * (3f - 2f * near)),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(cover * CoverCornerFraction + reach - inset),
                blendMode = BlendMode.Src,
            )
        }
    }
    return mask
}
