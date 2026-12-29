package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.runtime.Composable
import coil3.PlatformContext

@Composable
expect fun rememberResolvedCoverModel(model: Any?): Any?

/** Turns [model] into something Coil can load reliably; returns it unchanged when there is nothing to resolve. */
expect suspend fun resolveCoverModel(context: PlatformContext, model: Any?): Any?

expect fun logCoverLoadError(model: Any?, error: Throwable)
