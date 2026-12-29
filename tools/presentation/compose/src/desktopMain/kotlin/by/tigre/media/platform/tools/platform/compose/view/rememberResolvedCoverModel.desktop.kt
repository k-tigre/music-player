package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.runtime.Composable
import coil3.PlatformContext

@Composable
actual fun rememberResolvedCoverModel(model: Any?): Any? = model

actual suspend fun resolveCoverModel(context: PlatformContext, model: Any?): Any? = model

actual fun logCoverLoadError(model: Any?, error: Throwable) = Unit
