package com.calm.launcher.core.designsystem

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

/**
 * Vertical list with drag-to-reorder. Put the [handle] modifier on whatever the user should grab.
 * The new order is reported once, when the finger lifts.
 */
@Composable
fun <T : Any> ReorderableList(
    items: List<T>,
    key: (T) -> Any,
    onReorder: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    row: @Composable (item: T, handle: Modifier) -> Unit,
) {
    val listState = rememberLazyListState()
    var order by remember { mutableStateOf(items) }
    var dragKey by remember { mutableStateOf<Any?>(null) }
    var dragDelta by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(items) { if (dragKey == null) order = items }

    LazyColumn(state = listState, modifier = modifier) {
        items(order, key = key) { item ->
            val k = key(item)
            val dragging = k == dragKey
            val handle = Modifier.pointerInput(k) {
                detectDragGestures(
                    onDragStart = { dragKey = k; dragDelta = 0f },
                    onDragEnd = { dragKey = null; dragDelta = 0f; onReorder(order) },
                    onDragCancel = { dragKey = null; dragDelta = 0f; order = items },
                    onDrag = { change, amount ->
                        change.consume()
                        dragDelta += amount.y
                        val visible = listState.layoutInfo.visibleItemsInfo
                        // Wait until the layout reflects the latest swap before evaluating the next one.
                        val visibleKeys = visible.map { it.key }
                        val expected = order.map(key).filter { it in visibleKeys }
                        if (visibleKeys != expected) return@detectDragGestures
                        val info = visible.firstOrNull { it.key == k } ?: return@detectDragGestures
                        val center = info.offset + info.size / 2f + dragDelta
                        val target = visible.firstOrNull { it.key != k && center >= it.offset && center <= it.offset + it.size }
                        if (target != null) {
                            val newOffset = if (target.index > info.index) target.offset + target.size - info.size else target.offset
                            val next = order.toMutableList()
                            next.add(target.index, next.removeAt(info.index))
                            order = next
                            dragDelta -= (newOffset - info.offset)
                        }
                    },
                )
            }
            Box(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = if (dragging) dragDelta else 0f }
            ) { row(item, handle) }
        }
    }
}
