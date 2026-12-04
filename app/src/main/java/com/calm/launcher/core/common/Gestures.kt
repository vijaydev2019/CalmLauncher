package com.calm.launcher.core.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Detects swipes without consuming events, so child lists keep scrolling normally.
 *
 * - Vertical swipes only fire if the gesture *started* with nothing left to scroll in that direction.
 * - Horizontal swipes that start within [edgeGuardPx] of the left/right screen edge are ignored,
 *   because that zone belongs to Android's system back gesture.
 */
fun Modifier.swipeGestures(
    thresholdPx: Float,
    canSwipeUp: () -> Boolean,
    canSwipeDown: () -> Boolean,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    edgeGuardPx: Float = 0f,
): Modifier = composed {
    val up by rememberUpdatedState(onSwipeUp)
    val down by rememberUpdatedState(onSwipeDown)
    val left by rememberUpdatedState(onSwipeLeft)
    val right by rememberUpdatedState(onSwipeRight)
    val canUp by rememberUpdatedState(canSwipeUp)
    val canDown by rememberUpdatedState(canSwipeDown)
    pointerInput(thresholdPx, edgeGuardPx) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val startedUp = canUp()
            val startedDown = canDown()
            val startX = first.position.x
            val nearEdge = startX < edgeGuardPx || startX > size.width - edgeGuardPx
            var dx = 0f
            var dy = 0f
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.size > 1) return@awaitEachGesture // ignore multi-touch
                val change = event.changes.firstOrNull { it.id == first.id } ?: return@awaitEachGesture
                dx += change.position.x - change.previousPosition.x
                dy += change.position.y - change.previousPosition.y
                if (!change.pressed) break
            }
            when {
                abs(dy) >= thresholdPx && abs(dy) > abs(dx) * 1.5f ->
                    if (dy < 0 && startedUp) up() else if (dy > 0 && startedDown) down()
                abs(dx) >= thresholdPx && abs(dx) > abs(dy) * 1.5f && !nearEdge ->
                    if (dx < 0) left() else right()
            }
        }
    }
}
