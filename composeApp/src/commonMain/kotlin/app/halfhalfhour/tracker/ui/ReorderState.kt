package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.collectLatest

/**
 * Dragging one list item among its [Drag.order] siblings. The new order lives here while the
 * finger is down; the caller saves it on drop and calls [finish] once the saved list arrives.
 */
class ReorderState(private val list: LazyListState) {
    data class Drag(val key: String, val order: List<String>, val dropped: Boolean = false)

    var drag: Drag? by mutableStateOf(null)
        private set
    var offsetY: Float by mutableFloatStateOf(0f)
        private set

    fun start(key: String, siblings: List<String>) {
        drag = Drag(key, siblings)
        offsetY = 0f
    }

    fun dragBy(dy: Float) {
        offsetY += dy
        swapIfOverSibling()
    }

    /** Ends the gesture. Returns the item's new place, or null when it has not moved. */
    fun drop(siblings: List<String>): Int? {
        val d = drag ?: return null
        offsetY = 0f
        val moved = d.order != siblings
        drag = if (moved) d.copy(dropped = true) else null
        return if (moved) d.order.indexOf(d.key) else null
    }

    fun finish() {
        drag = null
        offsetY = 0f
    }

    /** Scrolls while the dragged item is held at the top or bottom edge. Runs until cancelled. */
    suspend fun scrollAtEdges(stepPx: Float) {
        snapshotFlow { edge() }.collectLatest { edge ->
            while (edge != 0) {
                withFrameNanos { }
                val scrolled = list.scrollBy(edge * stepPx)
                if (scrolled == 0f) break
                offsetY += scrolled
                swapIfOverSibling()
            }
        }
    }

    /** -1 when the dragged item is over the top edge, 1 over the bottom edge, otherwise 0. */
    private fun edge(): Int {
        val item = drag?.takeUnless { it.dropped }?.let { itemWith(it.key) } ?: return 0
        val top = item.offset + offsetY
        return when {
            top < list.layoutInfo.viewportStartOffset -> -1
            top + item.size > list.layoutInfo.viewportEndOffset -> 1
            else -> 0
        }
    }

    private fun swapIfOverSibling() {
        val d = drag ?: return
        val item = itemWith(d.key) ?: return
        val middle = item.offset + offsetY + item.size / 2f
        val over = list.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key != d.key && it.key in d.order && middle >= it.offset && middle < it.offset + it.size
        } ?: return
        val newOffset = if (over.offset > item.offset) over.offset + over.size - item.size else over.offset
        // Keep the list still: without this it would follow the first visible item as it moves.
        list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        drag = d.copy(
            order = d.order.toMutableList().apply {
                remove(d.key)
                add(d.order.indexOf(over.key), d.key)
            },
        )
        offsetY += item.offset - newOffset
    }

    private fun itemWith(key: String): LazyListItemInfo? = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
}
