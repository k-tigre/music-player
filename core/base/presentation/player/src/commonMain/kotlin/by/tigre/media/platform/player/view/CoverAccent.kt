package by.tigre.media.platform.player.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration

/** WCAG asks for 3:1 for controls. The backdrop shines through under them, so there is some margin. */
private const val ControlContrast = 4f
private const val AccentSteps = 20

/** Color of the player controls taken from the cover; the theme color when there is no cover. */
@Composable
internal fun animateCoverAccent(art: CoverArt?, background: Color): State<Color> {
    val fallback = MaterialTheme.colorScheme.secondary
    val target = remember(art, background, fallback) {
        art?.dominantColor?.readableOn(background) ?: fallback
    }
    return animateColorAsState(target, tween(MotionDuration.MediaMillis), label = "coverAccent")
}

/** The same hue, darkened on a light [background] or lightened on a dark one until it is readable. */
internal fun Color.readableOn(background: Color, contrast: Float = ControlContrast): Color {
    val end = if (background.luminance() > 0.5f) Color.Black else Color.White
    return (0..AccentSteps)
        .asSequence()
        .map { lerp(this, end, it.toFloat() / AccentSteps) }
        .firstOrNull { it.contrastWith(background) >= contrast }
        ?: end
}

internal fun Color.contrastWith(other: Color): Float {
    val a = luminance() + 0.05f
    val b = other.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b)
}

internal fun Color.contentColor(): Color = if (contrastWith(Color.White) >= 3f) Color.White else Color.Black
