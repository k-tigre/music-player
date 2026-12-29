package by.tigre.media.platform.tools.platform.compose.view

import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import by.tigre.media.platform.tools.platform.utils.CoverArtCache
import coil3.PlatformContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Without the memo every new composition starts from the raw content:// model and reloads
// the picture as soon as the file is known, which reads as a blink.
private val resolvedModels = LruCache<Any, Any>(512)

@Composable
actual fun rememberResolvedCoverModel(model: Any?): Any? {
    val context = LocalContext.current.applicationContext
    return produceState(initialValue = model?.let(resolvedModels::get) ?: model, model) {
        value = resolveCoverModel(context, model)
    }.value
}

actual suspend fun resolveCoverModel(context: PlatformContext, model: Any?): Any? {
    if (model == null) return null
    resolvedModels.get(model)?.let { return it }
    val resolved = withContext(Dispatchers.IO) {
        CoverArtCache.resolveForDisplay(context, model)
    }
    if (resolved != null && resolved != model) {
        resolvedModels.put(model, resolved)
    }
    return resolved
}

actual fun logCoverLoadError(model: Any?, error: Throwable) {
    Log.w("CoverArt", "Coil failed model=$model: ${error.message}", error)
}
