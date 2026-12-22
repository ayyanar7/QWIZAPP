package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Navigates back via [onSwipeLeft] only when the user completes a deliberate
 * right-to-left swipe past [thresholdDp].
 *
 * - Vertical scrolls (LazyColumn / verticalScroll) do NOT block valid left swipes.
 * - Horizontal scrollables (subject/topic carousels, palettes) DO win cleanly when
 *   they consume horizontal drag steps.
 * - Rightward swipes strictly perform NO action and are never consumed, even if
 *   the finger jitters slightly left before lifting.
 */
fun Modifier.swipeLeftToGoBack(
    enabled: Boolean = true,
    thresholdDp: Dp = 68.dp,
    onSwipeLeft: () -> Unit
): Modifier = composed {
    if (!enabled) return@composed this
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val density = LocalDensity.current
    val thresholdPx = with(density) { thresholdDp.toPx() }
    val rightCancelSlopPx = with(density) { 14.dp.toPx() }

    this.pointerInput(enabled, thresholdPx, rightCancelSlopPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startX = down.position.x
            val startY = down.position.y
            var lastDx = 0f
            var lastDy = 0f
            var consumedByHorizontalChild = false
            var swipedRight = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val stepDx = change.position.x - change.previousPosition.x
                val stepDy = change.position.y - change.previousPosition.y
                if (change.isConsumed && abs(stepDx) > abs(stepDy) && abs(stepDx) > 1f) {
                    consumedByHorizontalChild = true
                }

                val dx = change.position.x - startX
                val dy = change.position.y - startY
                lastDx = dx
                lastDy = dy

                if (dx > rightCancelSlopPx) {
                    swipedRight = true
                }

                if (!change.pressed) {
                    val isDeliberateLeftSwipe = !consumedByHorizontalChild &&
                        !swipedRight &&
                        lastDx <= -thresholdPx &&
                        abs(lastDx) > abs(lastDy) * 1.15f
                    if (isDeliberateLeftSwipe) {
                        currentOnSwipeLeft()
                    }
                    break
                }
            }
        }
    }
}
