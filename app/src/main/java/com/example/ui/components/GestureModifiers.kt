package com.example.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Triggers [onSwipeLeft] when the user completes an unconsumed horizontal drag
 * moving from right to left past [thresholdDp]. Horizontal scrollable children
 * (such as FilterChip rows) consume their own drag events so they won't
 * accidentally trigger back navigation.
 */
fun Modifier.swipeLeftToGoBack(
    enabled: Boolean = true,
    thresholdDp: Dp = 88.dp,
    onSwipeLeft: () -> Unit
): Modifier = composed {
    if (!enabled) return@composed this
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val thresholdPx = with(LocalDensity.current) { thresholdDp.toPx() }
    this.pointerInput(enabled, thresholdPx) {
        var totalDragX = 0f
        var consumedByChild = false
        detectHorizontalDragGestures(
            onDragStart = {
                totalDragX = 0f
                consumedByChild = false
            },
            onDragCancel = {
                totalDragX = 0f
                consumedByChild = false
            },
            onDragEnd = {
                if (!consumedByChild && totalDragX <= -thresholdPx) {
                    currentOnSwipeLeft()
                }
                totalDragX = 0f
                consumedByChild = false
            },
            onHorizontalDrag = { change, dragAmount ->
                if (change.isConsumed) {
                    consumedByChild = true
                } else {
                    totalDragX += dragAmount
                }
            }
        )
    }
}
