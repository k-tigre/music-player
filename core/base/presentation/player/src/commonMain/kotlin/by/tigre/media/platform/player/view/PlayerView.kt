package by.tigre.media.platform.player.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import by.tigre.media.platform.tools.platform.compose.view.rememberAppIconPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import by.tigre.media.platform.player.component.BasePlayerComponent
import by.tigre.media.platform.player.component.RepeatMode
import by.tigre.media.platform.player.component.PlayerComponent
import by.tigre.media.platform.player.component.PlayerItem
import by.tigre.media.platform.tools.platform.compose.ComposableView
import by.tigre.media.platform.tools.platform.compose.statusBarsPaddingUnlessHandled
import by.tigre.media.platform.tools.platform.compose.view.EmptyScreen
import by.tigre.media.platform.tools.platform.compose.view.MotionDuration
import by.tigre.media.platform.tools.platform.compose.view.sheetDraggable
import kotlinx.coroutines.delay


class PlayerView(
    private val component: PlayerComponent,
    private val config: Config,
    private val topBarContent: (@Composable () -> Unit)? = null,
    private val chapterTitleContent: (@Composable (title: String) -> Unit)? = null,
) : ComposableView {

    @Composable
    override fun Draw(modifier: Modifier) {
        val current = component.currentItem.collectAsState().value
        val motion = remember { TrackMotion() }
        val stage = rememberPlayerStage(current)
        PreloadCovers(component.nearbyCovers)
        val showBackdrop = stage != null && config.dynamicBackdropEnabled && !stage.item.isExternal
        val accent by animateCoverAccent(
            art = stage?.art.takeIf { showBackdrop },
            background = MaterialTheme.colorScheme.surface,
        )

        Box(
            modifier = modifier
                .fillMaxSize()
                .sheetDraggable()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            if (showBackdrop) {
                PlayerBackdrop(
                    art = stage.art,
                    modifier = Modifier.fillMaxSize(),
                    edgeToEdge = true,
                ) {}
            }

            Column(modifier = Modifier.fillMaxSize()) {
                val topBarColor by animateColorAsState(
                    targetValue = topBarContentColor(stage?.art?.dominantColor.takeIf { showBackdrop }),
                    animationSpec = tween(MotionDuration.MediaMillis),
                    label = "topBarContentColor",
                )
                CompositionLocalProvider(LocalContentColor provides topBarColor) {
                    if (topBarContent != null) {
                        topBarContent()
                    } else {
                        DrawDefaultTopBar()
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (stage != null) {
                        DrawItem(
                            modifier = Modifier.fillMaxSize(),
                            stage = stage,
                            motion = motion,
                            accent = accent,
                        )
                    } else if (current == null) {
                        EmptyScreen(
                            reloadAction = config.emptyScreenAction,
                            title = config.emptyScreenTitle,
                            message = config.emptyScreenMessage,
                            actionTitle = config.emptyScreenActionTitle,
                        )
                    }
                }
            }
        }
    }

    /** The top bar lies right on the blurred cover, so theme colors may not be readable there. */
    @Composable
    private fun topBarContentColor(backdropColor: Color?): Color = when {
        backdropColor == null -> MaterialTheme.colorScheme.onSurface
        backdropColor.isBright() -> Color.Black.copy(alpha = 0.87f)
        else -> Color.White
    }

    @Composable
    private fun DrawDefaultTopBar() {
        var menuExpanded by remember { mutableStateOf(false) }
        val eqAvailable = component.playbackEqualizer.isAvailable.collectAsState()
        val presetNames = component.playbackEqualizer.presetNames.collectAsState()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPaddingUnlessHandled(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = component::showQueue) {
                Icon(
                    contentDescription = null,
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        contentDescription = null,
                        imageVector = Icons.Default.MoreVert,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (eqAvailable.value && presetNames.value.isNotEmpty()) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = config.equalizerMenuLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                component.showEqualizer()
                            },
                        )
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text(config.queueMenuLabel) },
                        onClick = {
                            menuExpanded = false
                            component.showQueue()
                        },
                    )
                    if (config.settingsMenuLabel != null) {
                        DropdownMenuItem(
                            text = { Text(config.settingsMenuLabel) },
                            onClick = {
                                menuExpanded = false
                                component.showSettings()
                            },
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun DrawItem(modifier: Modifier, stage: PlayerStage, motion: TrackMotion, accent: Color) {
        val fromEnd = motion.entersFromEnd(stage.item.motionIdentity())
        var seekFlash by remember { mutableStateOf("") }
        var seekFlashId by remember { mutableIntStateOf(0) }
        val seekFlashVisibility = remember { MutableTransitionState(false) }
        LaunchedEffect(seekFlashId) {
            if (seekFlashId == 0) return@LaunchedEffect
            seekFlashVisibility.targetState = true
            delay(MotionDuration.MediaMillis.toLong())
            seekFlashVisibility.targetState = false
        }
        val isPlaying = component.state.collectAsState().value == BasePlayerComponent.State.Playing
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            CoverStage(
                stage = stage,
                fromEnd = fromEnd,
                isPlaying = isPlaying,
                swipeEnabled = config.actionsMode == ActionsMode.ChapterButtons,
                onNext = {
                    motion.onNext()
                    component.next()
                },
                onPrevious = {
                    motion.onPrevious()
                    component.prev()
                },
                placeholder = rememberAppIconPainter(),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                glow = rememberCoverGlow(component.bassPulse, isPlaying),
            )

            TrackTextMotion(
                item = stage.item,
                fromEnd = fromEnd,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            ) { animatedItem ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                ) {
                    if (chapterTitleContent != null) {
                        chapterTitleContent.invoke(animatedItem.title)
                    } else {
                        Text(
                            text = animatedItem.title,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(),
                        )
                    }

                    Text(
                        text = animatedItem.subtitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (animatedItem.canReturnToQueue && config.returnToQueueLabel != null) {
                        TextButton(onClick = component::returnToQueue) {
                            Text(text = config.returnToQueueLabel)
                        }
                    }
                }
            }

            if (config.actionsMode == ActionsMode.SeekButtons) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SeekFlashLabel(
                        visibleState = seekFlashVisibility,
                        label = seekFlash,
                        color = accent,
                    )
                }
            }

            DrawProgress(Modifier.padding(top = 16.dp), accent)
            DrawActions(
                modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
                item = stage.item,
                motion = motion,
                accent = accent,
                onSeekFlash = { label ->
                    seekFlash = label
                    seekFlashId += 1
                },
            )
        }
    }

    @Composable
    private fun DrawProgress(modifier: Modifier, accent: Color) {
        val fraction = component.fraction.collectAsState()

        PlayerProgressSlider(
            fraction = fraction.value,
            onSeekTo = component::seekTo,
            onSeekCommitted = component::onSeekCommitted,
            modifier = modifier.fillMaxWidth(),
            color = accent,
        )

        Row(
            modifier = Modifier.offset(y = (-12).dp)
        ) {
            val position = component.position.collectAsState()
            Text(
                modifier = Modifier.padding(horizontal = 4.dp),
                text = position.value.current,
                style = MaterialTheme.typography.labelMedium,
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                modifier = Modifier.padding(horizontal = 4.dp),
                text = position.value.left,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }

    @Composable
    private fun DrawActions(
        modifier: Modifier,
        item: PlayerItem,
        motion: TrackMotion,
        accent: Color,
        onSeekFlash: (String) -> Unit,
    ) {
        if (config.actionsMode == ActionsMode.SeekButtons) {
            DrawSeekActions(modifier, accent, onSeekFlash)
            return
        }

        val showOrderMode = config.showOrderModeButton && !item.isExternal

        Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val state = component.state.collectAsState()
            val shuffleEnabled = component.shuffleEnabled.collectAsState().value
            val repeatMode = component.repeatMode.collectAsState().value
            val repeatActive = repeatMode != RepeatMode.Off

            if (showOrderMode) {
                PlaybackModeIconButton(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    onClick = component::toggleShuffle,
                    active = shuffleEnabled,
                    imageVector = Icons.Default.Shuffle,
                    iconSize = 28.dp,
                    containerSize = 48.dp,
                    activeIconTint = accent,
                    activeBackground = accent.copy(alpha = 0.2f),
                )
            } else {
                Spacer(modifier = Modifier.size(56.dp))
            }

            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                modifier = Modifier.align(Alignment.CenterVertically),
                onClick = {
                    motion.onPrevious()
                    component.prev()
                },
            ) {
                Icon(
                    contentDescription = null,
                    imageVector = Icons.Default.SkipPrevious,
                    modifier = Modifier.size(56.dp)
                )
            }

            PlayPauseIconButton(
                modifier = Modifier.align(Alignment.CenterVertically),
                isPlaying = state.value == BasePlayerComponent.State.Playing,
                onClick = if (state.value == BasePlayerComponent.State.Playing) {
                    component::pause
                } else {
                    component::play
                },
                iconSize = 40.dp,
                tint = accent.contentColor(),
                containerColor = accent,
                containerSize = PlayButtonSize,
            )

            IconButton(
                modifier = Modifier.align(Alignment.CenterVertically),
                onClick = {
                    motion.onNext()
                    component.next()
                },
            ) {
                Icon(
                    contentDescription = null,
                    imageVector = Icons.Default.SkipNext,
                    modifier = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (showOrderMode) {
                PlaybackModeIconButton(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    onClick = component::cycleRepeat,
                    active = repeatActive,
                    imageVector = when (repeatMode) {
                        RepeatMode.One -> Icons.Default.RepeatOne
                        RepeatMode.All, RepeatMode.Off -> Icons.Default.Repeat
                    },
                    iconSize = 28.dp,
                    containerSize = 48.dp,
                    activeIconTint = accent,
                    activeBackground = accent.copy(alpha = 0.2f),
                )
            } else {
                Spacer(modifier = Modifier.size(56.dp))
            }
        }
    }

    @Composable
    private fun DrawSeekActions(modifier: Modifier, accent: Color, onSeekFlash: (String) -> Unit) {
        val state = component.state.collectAsState()
        val isPlaying = state.value == BasePlayerComponent.State.Playing

        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.weight(1f))
            SeekControlSlot(
                onClick = {
                    onSeekFlash("−${config.seek1MinuteDurationCaption}")
                    component.seekBack1Minute()
                },
                imageVector = Icons.Filled.FastRewind,
                caption = config.seek1MinuteDurationCaption,
                contentDescription = config.seekBack1MinuteLabel,
            )
            SeekControlSlot(
                onClick = {
                    onSeekFlash("−${config.seek15SecondsDurationCaption}")
                    component.seekBack15Seconds()
                },
                imageVector = Icons.Filled.FastRewind,
                caption = config.seek15SecondsDurationCaption,
                contentDescription = config.seekBack15SecondsLabel,
            )
            SeekControlSlot(
                onClick = if (isPlaying) component::pause else component::play,
                contentDescription = if (isPlaying) "Pause" else "Play",
                caption = null,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedPlayPauseIcon(
                        isPlaying = isPlaying,
                        iconSize = SeekPlayIconSize,
                        tint = accent.contentColor(),
                    )
                }
            }
            SeekControlSlot(
                onClick = {
                    onSeekFlash("+${config.seek15SecondsDurationCaption}")
                    component.seekForward15Seconds()
                },
                imageVector = Icons.Filled.FastForward,
                caption = config.seek15SecondsDurationCaption,
                contentDescription = config.seekForward15SecondsLabel,
            )
            SeekControlSlot(
                onClick = {
                    onSeekFlash("+${config.seek1MinuteDurationCaption}")
                    component.seekForward1Minute()
                },
                imageVector = Icons.Filled.FastForward,
                caption = config.seek1MinuteDurationCaption,
                contentDescription = config.seekForward1MinuteLabel,
            )
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun seekCaptionHeight(): Dp {
        val style = MaterialTheme.typography.labelMedium
        return with(LocalDensity.current) {
            style.lineHeight.toDp()
        }
    }

    @Composable
    private fun SeekControlSlot(
        onClick: () -> Unit,
        imageVector: ImageVector,
        contentDescription: String,
        caption: String?,
    ) {
        val color = MaterialTheme.colorScheme.onSurface
        SeekControlSlot(
            onClick = onClick,
            contentDescription = contentDescription,
            caption = caption,
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                modifier = Modifier.size(SeekControlIconSize),
                tint = color,
            )
        }
    }

    @Composable
    private fun SeekControlSlot(
        onClick: () -> Unit,
        contentDescription: String,
        caption: String?,
        icon: @Composable () -> Unit,
    ) {
        val color = MaterialTheme.colorScheme.onSurface
        Column(
            modifier = Modifier
                .defaultMinSize(minWidth = SeekControlSlotMinWidth)
                .semantics {
                    role = Role.Button
                    this.contentDescription = contentDescription
                }
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(SeekControlIconAreaSize),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Box(
                modifier = Modifier
                    .height(seekCaptionHeight())
                    .widthIn(min = SeekControlSlotMinWidth),
                contentAlignment = Alignment.Center,
            ) {
                if (caption != null) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    private companion object {
        private val SeekControlIconAreaSize = 48.dp
        private val SeekControlIconSize = 40.dp
        private val SeekPlayIconSize = 30.dp
        private val PlayButtonSize = 68.dp
        private val SeekControlSlotMinWidth = 56.dp
    }

    data class Config(
        val emptyScreenAction: () -> Unit,
        val emptyScreenTitle: String,
        val emptyScreenMessage: String,
        val emptyScreenActionTitle: String,
        val dynamicBackdropEnabled: Boolean = true,
        val showOrderModeButton: Boolean = true,
        val actionsMode: ActionsMode = ActionsMode.ChapterButtons,
        val seekBack1MinuteLabel: String = "-1m",
        val seekBack15SecondsLabel: String = "-15s",
        val seekForward15SecondsLabel: String = "+15s",
        val seekForward1MinuteLabel: String = "+1m",
        val seek15SecondsDurationCaption: String = "15s",
        val seek1MinuteDurationCaption: String = "1m",
        val equalizerMenuLabel: String = "Equalizer",
        val queueMenuLabel: String = "Queue",
        val settingsMenuLabel: String? = null,
        val returnToQueueLabel: String? = null,
    )

    enum class ActionsMode {
        ChapterButtons,
        SeekButtons,
    }
}

@Composable
private fun SeekFlashLabel(
    visibleState: MutableTransitionState<Boolean>,
    label: String,
    color: Color,
) {
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(MotionDuration.ControlMillis)) +
            scaleIn(initialScale = 0.92f, animationSpec = tween(MotionDuration.ControlMillis)),
        exit = fadeOut(tween(MotionDuration.MediaMillis)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = color,
        )
    }
}
