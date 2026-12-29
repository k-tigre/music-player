package by.tigre.media.platform.tools.platform.compose.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.extensions.compose.stack.animation.StackAnimation
import com.arkivanov.decompose.router.stack.ChildStack
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

private const val CloseFraction = 0.12f
private const val OpenTravel = 0.14f
private const val DraggedTravel = 0.35f
private const val BaseScale = 0.06f
private const val NavigationTimeoutMillis = 300L
private val CloseVelocity = 400.dp
private val SheetCorner = 28.dp

enum class SheetLayerRole { Base, Sheet, Overlay }

/** Drag of the sheet screen. [onClose] must navigate away from it, otherwise the sheet springs back. */
@Stable
class SheetState(private val onClose: () -> Unit) {
    // Written synchronously: the release comes right after the last move and must see the whole path.
    private var drag by mutableFloatStateOf(0f)
    private val settling = MutatorMutex()
    private var height by mutableFloatStateOf(0f)

    /** Whether the stack is showing the sheet or heading to it. */
    internal var isOnTop by mutableStateOf(false)

    /** The user holds the sheet away from its place, the screen below shows through. */
    val isPeeking: Boolean by derivedStateOf { drag > 0f }

    /** 0 in place, 1 when dragged by the full height. */
    val dragFraction: Float get() = if (height > 0f) dragPx / height else 0f

    internal val dragPx: Float get() = drag

    internal fun onHeightChanged(value: Int) {
        height = value.toFloat()
    }

    internal fun dragBy(delta: Float) {
        drag = (drag + delta).coerceAtLeast(0f)
    }

    /** Stops the sheet on its way back. */
    internal suspend fun grab() = settling.mutate { }

    internal suspend fun release(velocity: Float, closeVelocity: Float) {
        val close = velocity > closeVelocity || (dragFraction > CloseFraction && velocity > -closeVelocity)
        if (close) {
            onClose()
            // From here on the closing animation owns the sheet. No answer means there was nowhere to go.
            val isLeaving = withTimeoutOrNull(NavigationTimeoutMillis) { snapshotFlow { isOnTop }.first { !it } } != null
            if (isLeaving) return
        }
        settle(velocity)
    }

    internal suspend fun settle(velocity: Float = 0f) {
        settling.mutate {
            animate(
                initialValue = drag,
                targetValue = 0f,
                initialVelocity = velocity,
                animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow),
            ) { value, _ -> drag = value.coerceAtLeast(0f) }
        }
    }

    internal suspend fun reset() {
        settling.mutate { drag = 0f }
    }
}

val LocalSheetState = staticCompositionLocalOf<SheetState?> { null }

/** Lets the user pull the enclosing sheet down. Does nothing outside of [SheetStackAnimation]. */
@Composable
fun Modifier.sheetDraggable(): Modifier {
    val sheet = LocalSheetState.current ?: return this
    val closeVelocity = with(LocalDensity.current) { CloseVelocity.toPx() }
    return draggable(
        orientation = Orientation.Vertical,
        state = rememberDraggableState(sheet::dragBy),
        onDragStarted = { sheet.grab() },
        onDragStopped = { velocity -> sheet.release(velocity, closeVelocity) },
    )
}

/**
 * A base screen, a sheet over it that can be pulled down, and overlays fading over both.
 *
 * The order comes from [roleOf], not from the stack: AudioBook keeps the player at the root.
 * While the sheet is pulled, the base screen is composed below it and stays in the same slot when the sheet closes,
 * so its scroll position and images survive.
 */
class SheetStackAnimation<C : Any, T : Any>(
    private val sheet: SheetState,
    private val roleOf: (T) -> SheetLayerRole,
) : StackAnimation<C, T> {

    private inner class Layer(val child: Child.Created<C, T>, presence: Float) {
        val role = roleOf(child.instance)
        val presence = Animatable(presence)
        val holds = { other: Child.Created<C, T> -> child.key == other.key && child.instance === other.instance }
    }

    @Composable
    override fun invoke(
        stack: ChildStack<C, T>,
        modifier: Modifier,
        content: @Composable (child: Child.Created<C, T>) -> Unit,
    ) {
        val layers = remember { mutableStateListOf(Layer(stack.active, presence = 1f)) }
        var closingByDrag by remember { mutableStateOf(false) }

        // Written during composition on purpose: shared elements must meet in the frame the stack changes.
        val target = remember(stack.active.key, stack.active.instance) {
            layers.firstOrNull { it.holds(stack.active) }
                ?: Layer(stack.active, presence = 0f).also { layers += it }
        }
        val below = stack.backStack.lastOrNull { roleOf(it.instance) == SheetLayerRole.Base }
        val peeking = sheet.isPeeking && target.role == SheetLayerRole.Sheet
        remember(peeking, below?.key) {
            if (peeking && below != null && layers.none { it.holds(below) }) {
                layers += Layer(below, presence = 1f)
            }
        }

        SideEffect { sheet.isOnTop = target.role == SheetLayerRole.Sheet }
        LaunchedEffect(target) {
            closingByDrag = sheet.isPeeking && target.role != SheetLayerRole.Sheet
            val above = layers.filter { it !== target && it.role > target.role }
            val spec = tween<Float>(
                durationMillis = if (above.any { it.role == SheetLayerRole.Overlay } || target.role == SheetLayerRole.Overlay) {
                    MotionDuration.SiblingMillis
                } else {
                    MotionDuration.PlayerLayerMillis
                },
                easing = if (closingByDrag) LinearOutSlowInEasing else FastOutSlowInEasing,
            )
            coroutineScope {
                // Only the upper screen of the two moves, the lower one is already in place.
                if (above.isNotEmpty()) target.presence.snapTo(1f)
                launch { target.presence.animateTo(1f, spec) }
                above.forEach { launch { it.presence.animateTo(0f, spec) } }
                // Opened again while it was still closing after a pull.
                if (target.role == SheetLayerRole.Sheet) launch { sheet.settle() }
            }
            layers.removeAll { it !== target }
            if (target.role != SheetLayerRole.Sheet) sheet.reset()
            closingByDrag = false
        }
        LaunchedEffect(peeking) {
            // The sheet is back in place. When it closes instead, the base screen is the target and stays.
            if (!peeking && target.role == SheetLayerRole.Sheet && !target.presence.isRunning) {
                layers.removeAll { it !== target }
            }
        }

        val sheetLayer = layers.firstOrNull { it.role == SheetLayerRole.Sheet }
        Box(modifier.onSizeChanged { sheet.onHeightChanged(it.height) }) {
            layers.forEach { layer ->
                key(layer.child.key) {
                    Box(
                        modifier = Modifier
                            .zIndex(layer.role.ordinal.toFloat())
                            .then(
                                when (layer.role) {
                                    SheetLayerRole.Base -> Modifier.baseLayer {
                                        ((sheetLayer?.presence?.value ?: 0f) - sheet.dragFraction * 1.5f).coerceIn(0f, 1f)
                                    }

                                    SheetLayerRole.Sheet -> Modifier.sheetLayer(
                                        presence = { layer.presence.value },
                                        travel = { if (closingByDrag) DraggedTravel else OpenTravel },
                                    )

                                    SheetLayerRole.Overlay -> Modifier.graphicsLayer { alpha = layer.presence.value }
                                }
                            ),
                    ) {
                        CompositionLocalProvider(
                            LocalSheetState provides sheet.takeIf { layer.role == SheetLayerRole.Sheet },
                        ) {
                            content(layer.child)
                        }
                    }
                }
            }
            if (layers.size > 1) {
                Box(Modifier.matchParentSize().zIndex(SheetLayerRole.entries.size.toFloat()).consumeInput())
            }
        }
    }

    private fun Modifier.baseLayer(covered: () -> Float): Modifier = graphicsLayer {
        val scale = 1f - BaseScale * covered()
        scaleX = scale
        scaleY = scale
    }

    /**
     * The drag is a layout offset and the opening is a draw-time one. A shared element takes off from the layout
     * position, so it must follow the finger, but its destination must not move while the screen opens.
     */
    private fun Modifier.sheetLayer(presence: () -> Float, travel: () -> Float): Modifier = this
        .offset { IntOffset(0, sheet.dragPx.roundToInt()) }
        .graphicsLayer {
            val hidden = 1f - presence()
            // Opaque halfway through: two half-transparent screens would mix their texts.
            alpha = ((1f - hidden) * 2f).coerceAtMost(1f)
            translationY = size.height * travel() * hidden
            val lifted = (sheet.dragFraction * 12f + hidden * 4f).coerceAtMost(1f)
            if (lifted > 0f) {
                shape = RoundedCornerShape(topStart = SheetCorner * lifted, topEnd = SheetCorner * lifted)
                clip = true
            }
        }
}

private fun Modifier.consumeInput(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}
