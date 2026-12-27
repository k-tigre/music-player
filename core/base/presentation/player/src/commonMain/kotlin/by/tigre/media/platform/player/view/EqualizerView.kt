package by.tigre.media.platform.player.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import by.tigre.media.platform.tools.platform.compose.appTopBarWindowInsets
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import by.tigre.media.platform.playback.eq.AudioRouteId
import by.tigre.media.platform.playback.eq.EqContentKey
import by.tigre.media.platform.player.component.EqualizerComponent
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import by.tigre.media.platform.tools.platform.compose.resources.Res
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_add_custom_cd
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_app_volume
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_app_volume_cd
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_autosave_hint
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_context_album
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_context_artist
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_context_book
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_context_folder
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_custom
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_preset_bright
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_preset_flat
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_preset_night
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_preset_picker
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_preset_voice
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_preset_warm
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_rename_cancel
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_rename_ok
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_rename_title
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_route_bluetooth
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_route_desktop
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_route_other
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_route_speaker
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_route_wired
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_title
import by.tigre.media.platform.tools.platform.compose.resources.equalizer_unavailable
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MaxEqBandsDisplayed = 16
private const val MaxCustomPresets = 3

class EqualizerView(
    private val component: EqualizerComponent,
    private val showTopBar: Boolean = true,
) : ComposableView {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Draw(modifier: Modifier) {
        val available by component.playbackEqualizer.isAvailable.collectAsState()
        val title = stringResource(Res.string.equalizer_title)
        val presetPickerTitle = stringResource(Res.string.equalizer_preset_picker)
        val customPresetLabel = stringResource(Res.string.equalizer_custom)
        val unavailableMessage = stringResource(Res.string.equalizer_unavailable)

        val rootModifier = modifier
            .fillMaxSize()
            .then(if (showTopBar) Modifier.navigationBarsPadding() else Modifier)

        if (showTopBar) {
            Scaffold(
                modifier = rootModifier,
                topBar = {
                    TopAppBar(
                        title = { Text(title) },
                        windowInsets = appTopBarWindowInsets(),
                        navigationIcon = {
                            IconButton(onClick = component::close) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                )
                            }
                        },
                    )
                },
            ) { padding ->
                EqualizerBody(
                    available = available,
                    unavailableMessage = unavailableMessage,
                    presetPickerTitle = presetPickerTitle,
                    customPresetLabel = customPresetLabel,
                    contentPadding = padding,
                )
            }
        } else {
            EqualizerBody(
                available = available,
                unavailableMessage = unavailableMessage,
                presetPickerTitle = presetPickerTitle,
                customPresetLabel = customPresetLabel,
                contentPadding = PaddingValues(),
                modifier = rootModifier,
            )
        }
    }

    @Composable
    private fun EqualizerBody(
        available: Boolean,
        unavailableMessage: String,
        presetPickerTitle: String,
        customPresetLabel: String,
        contentPadding: PaddingValues,
        modifier: Modifier = Modifier,
    ) {
        if (!available) {
            Text(
                text = unavailableMessage,
                modifier = modifier
                    .padding(contentPadding)
                    .padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            return
        }

        val presetNames by component.playbackEqualizer.presetNames.collectAsState()
        val selected by component.playbackEqualizer.selectedPresetIndex.collectAsState()
        val centers by component.playbackEqualizer.bandCenterHz.collectAsState()
        val gains by component.playbackEqualizer.bandGainDb.collectAsState()
        val firstCustomIdx by component.playbackEqualizer.customPresetIndex.collectAsState()
        val customCount by component.playbackEqualizer.customPresetCount.collectAsState()
        val gainRange by component.playbackEqualizer.bandGainRangeDb.collectAsState()
        val profileStatus by component.profileStatus.collectAsState()

        val bodyScroll = rememberScrollState()
        val bandsScrollState = rememberScrollState()
        var renameTargetIndex by remember { mutableStateOf<Int?>(null) }
        var renameDraft by remember { mutableStateOf("") }

        val routeLabel = routeLabel(profileStatus.route.kind)
        val contentLabel = when (profileStatus.contentKind) {
            EqContentKey.Kind.Book -> stringResource(Res.string.equalizer_context_book)
            EqContentKey.Kind.Folder -> stringResource(Res.string.equalizer_context_folder)
            EqContentKey.Kind.Album -> stringResource(Res.string.equalizer_context_album)
            EqContentKey.Kind.Artist -> stringResource(Res.string.equalizer_context_artist)
            EqContentKey.Kind.None -> null
        }
        val hintText = stringResource(Res.string.equalizer_autosave_hint)
        val addCustomCd = stringResource(Res.string.equalizer_add_custom_cd)
        val canAddCustom =
            firstCustomIdx >= 0 && customCount in 1 until MaxCustomPresets

        Column(
            modifier = modifier
                .padding(contentPadding)
                .fillMaxSize()
                .verticalScroll(bodyScroll)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (contentLabel != null) "$routeLabel · $contentLabel" else routeLabel,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = presetPickerTitle,
                style = MaterialTheme.typography.titleMedium,
            )

            @OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presetNames.forEachIndexed { index, name ->
                    val isCustom =
                        firstCustomIdx >= 0 &&
                            index >= firstCustomIdx &&
                            index < firstCustomIdx + customCount
                    val label =
                        if (isCustom) {
                            localizedCustomPresetLabel(name, customPresetLabel)
                        } else {
                            localizedEqPresetLabel(name)
                        }
                    val selectedChip = selected == index
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (selectedChip) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.combinedClickable(
                            onClick = { component.playbackEqualizer.selectPreset(index) },
                            onLongClick = if (isCustom) {
                                {
                                    renameTargetIndex = index
                                    renameDraft = localizedCustomPresetLabel(name, customPresetLabel)
                                }
                            } else {
                                null
                            },
                        ),
                    ) {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (selectedChip) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                if (canAddCustom) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.combinedClickable(
                            onClick = { component.playbackEqualizer.addCustomPreset() },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = addCustomCd,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            renameTargetIndex?.let { target ->
                AlertDialog(
                    onDismissRequest = { renameTargetIndex = null },
                    title = { Text(stringResource(Res.string.equalizer_rename_title)) },
                    text = {
                        OutlinedTextField(
                            value = renameDraft,
                            onValueChange = { renameDraft = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val storageTitle =
                                    customPresetTitleToStorage(renameDraft, customPresetLabel)
                                component.playbackEqualizer.renameCustomPreset(target, storageTitle)
                                renameTargetIndex = null
                            },
                        ) {
                            Text(stringResource(Res.string.equalizer_rename_ok))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { renameTargetIndex = null }) {
                            Text(stringResource(Res.string.equalizer_rename_cancel))
                        }
                    },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
                    .horizontalScroll(bandsScrollState)
                    .pointerInput(bandsScrollState) {
                        forwardWheelToHorizontalScroll(bandsScrollState)
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Bottom,
            ) {
                component.appPlaybackVolume?.let { volCtrl ->
                    val volLinear by volCtrl.playbackVolume.collectAsState()
                    AppVolumeFaderColumn(
                        volumeLinear = volLinear,
                        onVolumeChange = volCtrl::setPlaybackVolume,
                        bottomLabel = stringResource(Res.string.equalizer_app_volume),
                        volumeSemanticsLabel = stringResource(Res.string.equalizer_app_volume_cd),
                        modifier = Modifier
                            .width(58.dp)
                            .fillMaxHeight(),
                    )
                }
                val bandCount = minOf(centers.size, MaxEqBandsDisplayed)
                for (index in 0 until bandCount) {
                    val hz = centers[index]
                    val g = gains.getOrNull(index) ?: 0f
                    EqBandFaderColumn(
                        hzLabel = formatBandHz(hz),
                        gainDb = g.coerceIn(gainRange.first, gainRange.second),
                        gainRange = gainRange.first..gainRange.second,
                        onGainChange = { component.playbackEqualizer.setBandGainDb(index, it) },
                        modifier = Modifier
                            .width(30.dp)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }

    @Composable
    private fun routeLabel(kind: AudioRouteId.Kind): String = when (kind) {
        AudioRouteId.Kind.Bluetooth -> stringResource(Res.string.equalizer_route_bluetooth)
        AudioRouteId.Kind.Speaker -> stringResource(Res.string.equalizer_route_speaker)
        AudioRouteId.Kind.Wired -> stringResource(Res.string.equalizer_route_wired)
        AudioRouteId.Kind.Desktop -> stringResource(Res.string.equalizer_route_desktop)
        AudioRouteId.Kind.Other -> stringResource(Res.string.equalizer_route_other)
    }

    @Composable
    private fun AppVolumeFaderColumn(
        volumeLinear: Float,
        onVolumeChange: (Float) -> Unit,
        bottomLabel: String,
        volumeSemanticsLabel: String,
        modifier: Modifier = Modifier,
    ) {
        Column(
            modifier = modifier.semantics { contentDescription = volumeSemanticsLabel },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${(volumeLinear * 100f).toInt().coerceIn(0, 100)}%",
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            VerticalGainFader(
                value = volumeLinear,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                showCenterZeroReference = false,
                fillActiveFromBottom = true,
            )
            Text(
                text = bottomLabel,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    @Composable
    private fun EqBandFaderColumn(
        hzLabel: String,
        gainDb: Float,
        gainRange: ClosedFloatingPointRange<Float>,
        onGainChange: (Float) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        var dragging by remember { mutableStateOf(false) }
        val shownGain by animateFloatAsState(
            targetValue = gainDb,
            animationSpec = if (dragging) snap() else tween(MotionDuration.ListItemMillis),
            label = "eqBandGain",
        )
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = formatDb(shownGain),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            VerticalGainFader(
                value = shownGain,
                onValueChange = onGainChange,
                onDraggingChange = { dragging = it },
                valueRange = gainRange,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            Text(
                text = hzLabel,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun VerticalGainFader(
        value: Float,
        onValueChange: (Float) -> Unit,
        valueRange: ClosedFloatingPointRange<Float>,
        modifier: Modifier = Modifier,
        showCenterZeroReference: Boolean = true,
        fillActiveFromBottom: Boolean = false,
        onDraggingChange: (Boolean) -> Unit = {},
    ) {
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        val activeFillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        val thumbColor = MaterialTheme.colorScheme.primary
        val zeroLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        val density = LocalDensity.current
        val minV = valueRange.start
        val maxV = valueRange.endInclusive

        BoxWithConstraints(
            modifier = modifier
                .clip(RoundedCornerShape(6.dp))
                .background(trackColor),
        ) {
            val hPx = if (constraints.hasBoundedHeight) {
                constraints.maxHeight.toFloat().coerceAtLeast(1f)
            } else {
                with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            }

            fun valueFromY(y: Float, heightPx: Float): Float {
                val h = heightPx.coerceAtLeast(1f)
                val t = (y / h).coerceIn(0f, 1f)
                return maxV - t * (maxV - minV)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(minV, maxV) {
                        detectTapGestures { offset ->
                            onValueChange(valueFromY(offset.y, size.height.toFloat()))
                        }
                    }
                    .pointerInput(minV, maxV) {
                        detectVerticalDragGestures(
                            onDragStart = { onDraggingChange(true) },
                            onDragEnd = { onDraggingChange(false) },
                            onDragCancel = { onDraggingChange(false) },
                        ) { change, _ ->
                            onValueChange(valueFromY(change.position.y, size.height.toFloat()))
                        }
                    },
            ) {
                val clamped = value.coerceIn(minV, maxV)
                val thumbFraction = (maxV - clamped) / (maxV - minV)
                val thumbCenterY = thumbFraction * hPx
                val zeroInRange = showCenterZeroReference && 0f in minV..maxV

                if (zeroInRange) {
                    val y0 = (maxV - 0f) / (maxV - minV) * hPx
                    val barTopPx = minOf(y0, thumbCenterY)
                    val barHeightPx = maxOf(abs(thumbCenterY - y0), with(density) { 3.dp.toPx() })
                    Box(
                        Modifier
                            .fillMaxWidth(0.42f)
                            .align(Alignment.TopCenter)
                            .offset(y = with(density) { barTopPx.toDp() })
                            .height(with(density) { barHeightPx.toDp() })
                            .clip(RoundedCornerShape(2.dp))
                            .background(activeFillColor),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.TopCenter)
                            .offset(y = with(density) { (y0 - 1.dp.toPx()).toDp() })
                            .background(zeroLineColor),
                    )
                } else {
                    if (fillActiveFromBottom) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.42f)
                                .align(Alignment.BottomCenter)
                                .fillMaxHeight((1f - thumbFraction).coerceIn(0.03f, 1f))
                                .background(activeFillColor),
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth(0.42f)
                                .align(Alignment.TopCenter)
                                .fillMaxHeight(thumbFraction.coerceIn(0.03f, 1f))
                                .background(activeFillColor),
                        )
                    }
                }

                val thumbDp = 16.dp
                val thumbRadiusPx = with(density) { (thumbDp / 2).toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(
                            y = with(density) {
                                (thumbCenterY - thumbRadiusPx).toDp().coerceAtLeast(0.dp)
                            },
                        )
                        .size(thumbDp)
                        .clip(CircleShape)
                        .background(thumbColor),
                )
            }
        }
    }

    private fun formatBandHz(hz: Float): String =
        when {
            hz >= 1000f && abs(hz - hz.roundToInt().toFloat()) < 0.5f ->
                (hz / 1000f).roundToInt().toString() + "k"

            hz >= 1000f -> "%.1fk".format(hz / 1000f).replace(",", ".")
            else -> "%.0f".format(hz)
        }

    private fun formatDb(db: Float): String =
        if (db >= 0f) "+%.1f".format(db).replace(",", ".")
        else "%.1f".format(db).replace(",", ".")
}

private fun localizedCustomPresetLabel(storedName: String, localizedCustom: String): String {
    val customPrefix = "Custom"
    return when {
        storedName.equals(customPrefix, ignoreCase = true) -> localizedCustom
        storedName.startsWith("$customPrefix ", ignoreCase = true) -> {
            val suffix = storedName.substring(customPrefix.length).trimStart()
            if (suffix.isEmpty()) localizedCustom else "$localizedCustom $suffix"
        }
        else -> storedName
    }
}

/** Maps dialog text back to stable storage ids for default custom slots. */
private fun customPresetTitleToStorage(draft: String, localizedCustom: String): String {
    val trimmed = draft.trim()
    if (trimmed.isEmpty()) return "Custom"
    if (trimmed.equals(localizedCustom, ignoreCase = true) ||
        trimmed.equals("Custom", ignoreCase = true)
    ) {
        return "Custom"
    }
    val locPrefix = "$localizedCustom "
    if (trimmed.startsWith(locPrefix, ignoreCase = true)) {
        val suffix = trimmed.substring(locPrefix.length).trim()
        return if (suffix.isEmpty()) "Custom" else "Custom $suffix"
    }
    val enPrefix = "Custom "
    if (trimmed.startsWith(enPrefix, ignoreCase = true)) {
        val suffix = trimmed.substring(enPrefix.length).trim()
        return if (suffix.isEmpty()) "Custom" else "Custom $suffix"
    }
    return trimmed
}

@Composable
private fun localizedEqPresetLabel(nameOrId: String): String =
    when (nameOrId.lowercase()) {
        "flat" -> stringResource(Res.string.equalizer_preset_flat)
        "voice" -> stringResource(Res.string.equalizer_preset_voice)
        "warm" -> stringResource(Res.string.equalizer_preset_warm)
        "bright" -> stringResource(Res.string.equalizer_preset_bright)
        "night" -> stringResource(Res.string.equalizer_preset_night)
        else -> nameOrId
    }

/**
 * Desktop often reports tiny [PointerInputChange.scrollDelta] per wheel notch (≈1); [ScrollState.dispatchRawDelta]
 * expects pixels. Large deltas usually come from a touchpad and are already pixel-like.
 */
private suspend fun PointerInputScope.forwardWheelToHorizontalScroll(scrollState: ScrollState) {
    val wheelLinePx = with(this) { 40.dp.toPx().coerceAtLeast(24f) }
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type != PointerEventType.Scroll) continue
            var delta = 0f
            for (change in event.changes) {
                delta += change.scrollDelta.y + change.scrollDelta.x
            }
            if (delta == 0f) continue
            val scaled =
                if (abs(delta) < 5f) delta * wheelLinePx
                else delta * 1.15f
            scrollState.dispatchRawDelta(-scaled)
            event.changes.forEach { it.consume() }
        }
    }
}
