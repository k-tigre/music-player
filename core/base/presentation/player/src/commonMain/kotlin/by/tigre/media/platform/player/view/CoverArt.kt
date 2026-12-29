package by.tigre.media.platform.player.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import by.tigre.media.platform.player.component.PlayerItem
import by.tigre.media.platform.tools.platform.compose.view.logCoverLoadError
import by.tigre.media.platform.tools.platform.compose.view.resolveCoverModel
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull

private const val CoverMaxSizePx = 1024
private const val CoverHoldMillis = 300L

/** A decoded cover. [painter] is null only in previews and screenshot tests, see [rememberPlayerStage]. */
@Immutable
internal class CoverArt(
    val model: Any,
    val painter: Painter?,
    val dominantColor: Color?,
)

/** What the player shows right now: a track together with its already decoded cover. */
@Immutable
internal class PlayerStage(
    val item: PlayerItem,
    val art: CoverArt?,
)

/** Last few decoded covers, shared by the mini and the full player. Main thread only. */
private object CoverArtStore {
    private const val Capacity = 6
    private val entries = LinkedHashMap<Any, CoverArt>()

    fun cached(model: Any?): CoverArt? = entries[model]

    suspend fun load(context: PlatformContext, model: Any): CoverArt? {
        cached(model)?.let { return it }
        val resolved = resolveCoverModel(context, model) ?: return null
        val request = ImageRequest.Builder(context)
            .data(resolved)
            .size(CoverMaxSizePx)
            .build()
        return when (val result = SingletonImageLoader.get(context).execute(request)) {
            is SuccessResult -> CoverArt(
                model = resolved,
                painter = result.image.asPainter(context),
                dominantColor = extractDominantCoverColor(result.image),
            ).also { put(model, it) }

            is ErrorResult -> {
                logCoverLoadError(resolved, result.throwable)
                null
            }
        }
    }

    private fun put(model: Any, art: CoverArt) {
        entries.remove(model)
        entries[model] = art
        while (entries.size > Capacity) {
            entries.remove(entries.keys.first())
        }
    }
}

private val PlayerItem.coverModel: Any?
    get() = coverUri.takeUnless { isExternal }

/**
 * Switches to [item] only once its cover is decoded, so a track change never animates a placeholder.
 * A cover slower than [CoverHoldMillis] does not hold the change back and is faded in later.
 */
@Composable
internal fun rememberPlayerStage(item: PlayerItem?): PlayerStage? {
    if (LocalInspectionMode.current) {
        return item?.let { PlayerStage(it, it.coverModel?.let { model -> CoverArt(model, null, null) }) }
    }

    val context = LocalPlatformContext.current
    var stage by remember {
        mutableStateOf(item?.let { PlayerStage(it, CoverArtStore.cached(it.coverModel)) })
    }
    LaunchedEffect(item) {
        val model = item?.coverModel
        if (item == null || model == null) {
            stage = item?.let { PlayerStage(it, null) }
            return@LaunchedEffect
        }
        coroutineScope {
            val loading = async { CoverArtStore.load(context, model) }
            val ready = withTimeoutOrNull(CoverHoldMillis) { loading.await() }
            stage = PlayerStage(item, ready)
            if (ready == null) {
                loading.await()?.let { stage = PlayerStage(item, it) }
            }
        }
    }
    return stage
}

/** Decodes [covers] in the background, so [rememberPlayerStage] finds them ready. */
@Composable
internal fun PreloadCovers(covers: Flow<List<Any>>) {
    if (LocalInspectionMode.current) return
    val context = LocalPlatformContext.current
    LaunchedEffect(covers) {
        covers.distinctUntilChanged().collectLatest { models ->
            models.forEach { CoverArtStore.load(context, it) }
        }
    }
}

/** Fills [modifier] with the cover, or with [placeholder] when there is none. */
@Composable
internal fun CoverArtImage(
    art: CoverArt?,
    placeholder: Painter?,
    modifier: Modifier = Modifier,
) {
    val painter = art?.painter ?: placeholder
    if (art != null && art.painter == null) {
        AsyncImage(
            model = art.model,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else if (painter != null) {
        Image(
            painter = painter,
            contentDescription = null,
            // The placeholder icon is transparent, the cover shadow must not show through it.
            modifier = if (art == null) {
                modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
            } else {
                modifier
            },
            contentScale = ContentScale.Crop,
        )
    }
}
