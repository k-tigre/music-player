package by.tigre.media.platform.player.view

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil3.Image
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual suspend fun extractDominantCoverColor(image: Image): Color? = withContext(Dispatchers.Default) {
    val source = image.toBitmap()
    // Palette reads pixels, which hardware bitmaps do not allow.
    val bitmap = if (source.config == Bitmap.Config.HARDWARE) {
        source.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        source
    }
    val palette = Palette.from(bitmap).generate()
    val swatch = palette.vibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
    swatch?.let { Color(it.rgb) }
}
