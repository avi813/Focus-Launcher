package com.focuslauncher.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/**
 * Android-style 3x3 dot pattern lock pad.
 * - Connects skipped intermediate dots automatically (e.g., 0 -> 2 connects 1).
 * - Requires at least [minDots] (default 4) dots.
 * - Emits canonical hyphen-separated string like "0-1-2-5-8" via [onPatternComplete].
 */
@Composable
fun PatternLockPad(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    minDots: Int = 4,
    onPatternStart: () -> Unit = {},
    onTooShort: () -> Unit = {},
    onPatternComplete: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnStart by rememberUpdatedState(onPatternStart)
    val currentOnTooShort by rememberUpdatedState(onTooShort)
    val currentOnComplete by rememberUpdatedState(onPatternComplete)

    var selectedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var currentPointer by remember { mutableStateOf<Offset?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val inactiveDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val activeColor = if (isError) errorColor else primaryColor

    fun nodeCenter(index: Int, width: Float, height: Float): Offset {
        val col = index % 3
        val row = index / 3
        val cellW = width / 3f
        val cellH = height / 3f
        return Offset(
            x = cellW * (col + 0.5f),
            y = cellH * (row + 0.5f)
        )
    }

    fun intermediateNode(from: Int, to: Int): Int? {
        val r1 = from / 3
        val c1 = from % 3
        val r2 = to / 3
        val c2 = to % 3
        if ((r1 + r2) % 2 == 0 && (c1 + c2) % 2 == 0) {
            val mid = ((r1 + r2) / 2) * 3 + ((c1 + c2) / 2)
            if (mid != from && mid != to) return mid
        }
        return null
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture

                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val hitRadius = (minOf(w, h) / 3f) * 0.36f

                    fun findHitNode(pos: Offset): Int? {
                        for (i in 0..8) {
                            val c = nodeCenter(i, w, h)
                            if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) return i
                        }
                        return null
                    }

                    val path = mutableListOf<Int>()
                    currentOnStart()

                    fun tryAdd(pos: Offset) {
                        val hit = findHitNode(pos) ?: return
                        if (hit in path) return
                        val prev = path.lastOrNull()
                        if (prev != null) {
                            val mid = intermediateNode(prev, hit)
                            if (mid != null && mid !in path) {
                                path.add(mid)
                            }
                        }
                        path.add(hit)
                        selectedNodes = path.toList()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    selectedNodes = emptyList()
                    currentPointer = down.position
                    tryAdd(down.position)
                    down.consume()

                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        currentPointer = change.position
                        tryAdd(change.position)
                        change.consume()
                    }

                    currentPointer = null
                    val finalPath = path.toList()
                    if (finalPath.size >= minDots) {
                        currentOnComplete(finalPath.joinToString("-"))
                    } else if (finalPath.isNotEmpty()) {
                        currentOnTooShort()
                    }
                    selectedNodes = emptyList()
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val lineStroke = 5.dp.toPx()
        val dotRadius = 7.dp.toPx()
        val activeDotRadius = 10.dp.toPx()
        val haloRadius = 22.dp.toPx()

        // Draw connecting lines between selected dots
        if (selectedNodes.size >= 2) {
            for (i in 0 until selectedNodes.lastIndex) {
                val start = nodeCenter(selectedNodes[i], w, h)
                val end = nodeCenter(selectedNodes[i + 1], w, h)
                drawLine(
                    color = activeColor.copy(alpha = 0.85f),
                    start = start,
                    end = end,
                    strokeWidth = lineStroke,
                    cap = StrokeCap.Round
                )
            }
        }

        // Draw rubber-band line to active finger position
        val pointer = currentPointer
        val lastNode = selectedNodes.lastOrNull()
        if (pointer != null && lastNode != null) {
            drawLine(
                color = activeColor.copy(alpha = 0.45f),
                start = nodeCenter(lastNode, w, h),
                end = pointer,
                strokeWidth = lineStroke,
                cap = StrokeCap.Round
            )
        }

        // Draw the 3x3 dots
        for (i in 0..8) {
            val center = nodeCenter(i, w, h)
            val isSelected = i in selectedNodes
            if (isSelected) {
                drawCircle(
                    color = activeColor.copy(alpha = 0.22f),
                    radius = haloRadius,
                    center = center
                )
                drawCircle(
                    color = activeColor,
                    radius = activeDotRadius,
                    center = center
                )
            } else {
                drawCircle(
                    color = inactiveDotColor,
                    radius = dotRadius,
                    center = center
                )
            }
        }
    }
}
