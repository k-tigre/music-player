package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.memory.MemoryCache
import coil3.request.ImageRequest

@Composable
fun CoverThumbnail(
    model: Any?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    cornerRadius: Dp = 8.dp,
    fallbackIcon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val appIcon = rememberAppIconPainter()
    val placeholder: Painter = if (fallbackIcon != null) {
        rememberVectorPainter(fallbackIcon)
    } else {
        appIcon
    }
    val coilModel = rememberResolvedCoverModel(model)
    val imageModifier = modifier
        .size(size)
        .clip(shape)

    // Coil 3 throws NullRequestDataException if model is null; show placeholder instead.
    if (coilModel == null) {
        Image(
            painter = placeholder,
            contentDescription = null,
            modifier = imageModifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        val context = LocalPlatformContext.current
        val request = remember(coilModel) {
            ImageRequest.Builder(context)
                .data(coilModel)
                .placeholderMemoryCacheKey(LoadedCovers.keyOf(coilModel))
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = null,
            modifier = imageModifier,
            contentScale = ContentScale.Crop,
            transform = { state ->
                when (state) {
                    // The painter is already set when this cover is in memory, even in another size.
                    is AsyncImagePainter.State.Loading -> state.copy(painter = state.painter ?: placeholder)
                    is AsyncImagePainter.State.Error -> state.copy(painter = placeholder)
                    else -> state
                }
            },
            onState = { state ->
                when (state) {
                    is AsyncImagePainter.State.Success -> LoadedCovers.put(coilModel, state.result.memoryCacheKey)
                    is AsyncImagePainter.State.Error -> logCoverLoadError(model, state.result.throwable)
                    else -> Unit
                }
            },
        )
    }
}

/**
 * Where Coil keeps the covers shown so far. A cover opened in another size starts from that picture,
 * otherwise the placeholder would blink in the middle of a shared transition. Main thread only.
 */
private object LoadedCovers {
    private const val MaxSize = 512
    private val keys = LinkedHashMap<Any, MemoryCache.Key>()

    fun keyOf(model: Any): MemoryCache.Key? = keys[model]

    fun put(model: Any, key: MemoryCache.Key?) {
        if (key == null) return
        keys.remove(model)
        keys[model] = key
        if (keys.size > MaxSize) keys.remove(keys.keys.first())
    }
}
