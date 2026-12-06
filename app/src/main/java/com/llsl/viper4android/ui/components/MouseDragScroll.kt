package com.llsl.viper4android.ui.components

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Adds primary mouse-button dragging to an existing scroll container.
 * Compose's native touch, wheel and accessibility scrolling remain installed.
 * Wait for directional slop and let descendant controls consume their drags first.
 */
internal fun Modifier.mouseDragScroll(
    state: ScrollableState,
    orientation: Orientation = Orientation.Vertical,
    reverseDirection: Boolean = false,
): Modifier = pointerInput(state, orientation, reverseDirection) {
    coroutineScope {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) {
                return@awaitEachGesture
            }

            val slop = viewConfiguration.touchSlop
            var total = Offset.Zero
            var deltas: Channel<Float>? = null
            val direction = if (reverseDirection) 1f else -1f

            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed || !event.buttons.isPrimaryPressed || change.isConsumed) break

                    val movement = change.position - change.previousPosition
                    if (movement == Offset.Zero) continue

                    val axis = if (orientation == Orientation.Vertical) movement.y else movement.x
                    val active = deltas
                    if (active != null) {
                        change.consume()
                        if (active.trySend(axis * direction).isFailure) break
                        continue
                    }

                    total += movement
                    val along = if (orientation == Orientation.Vertical) total.y else total.x
                    val across = if (orientation == Orientation.Vertical) total.x else total.y
                    if (abs(across) > slop && abs(across) > abs(along)) break

                    if (abs(along) > slop && abs(along) >= abs(across)) {
                        val delta = (along - if (along > 0f) slop else -slop) * direction
                        // A nested list that cannot scroll in this direction leaves
                        // the gesture to its enclosing scroll container.
                        if ((delta > 0f && !state.canScrollForward) ||
                            (delta < 0f && !state.canScrollBackward)
                        ) break

                        val channel = Channel<Float>(Channel.UNLIMITED)
                        deltas = channel
                        change.consume()
                        channel.trySend(delta)
                        // Scroll through the normal mutation mutex, rather than
                        // dispatchRawDelta, so an in-flight animation is interrupted.
                        launch {
                            try {
                                state.scroll(MutatePriority.UserInput) {
                                    for (amount in channel) scrollBy(amount)
                                }
                            } finally {
                                channel.cancel()
                            }
                        }
                    } else {
                        // A parent may claim a gesture after our Main pass.
                        val final = awaitPointerEvent(PointerEventPass.Final)
                        if (final.changes.any { it.id == down.id && it.isConsumed }) break
                    }
                }
            } finally {
                deltas?.close()
            }
        }
    }
}

internal fun Modifier.mouseDragVerticalScroll(state: ScrollState): Modifier =
    mouseDragScroll(state).verticalScroll(state)

@Composable
internal fun Modifier.mouseDragHorizontalScroll(state: ScrollState): Modifier =
    mouseDragScroll(
        state,
        orientation = Orientation.Horizontal,
        reverseDirection = LocalLayoutDirection.current == LayoutDirection.Rtl,
    ).horizontalScroll(state)
