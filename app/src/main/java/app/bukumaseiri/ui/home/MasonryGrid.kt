package app.bukumaseiri.ui.home

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.ui.common.thumbRatio
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 段違い（メイソンリー）一覧のスクロール位置。
 * 列の割り振りは最初に確定させ、スクロール中に決め直さない（並びが入れ替わる揺れを防ぐ）。
 */
@Stable
class MasonryState(initial: Float) {
    var offset by mutableFloatStateOf(initial)
        private set
    var maxOffset by mutableFloatStateOf(0f)
        internal set
    var viewport by mutableIntStateOf(0)
        internal set
    internal var apply: () -> Unit = {}

    val scrollableState = ScrollableState { delta ->
        val old = offset
        offset = (old + delta).coerceIn(0f, maxOffset)
        apply()
        offset - old
    }

    val isScrolling: Boolean get() = scrollableState.isScrollInProgress
    val canScroll: Boolean get() = maxOffset > 0f
    val fraction: Float get() = if (maxOffset <= 0f) 0f else offset / maxOffset

    fun snapTo(value: Float) {
        offset = value.coerceIn(0f, maxOffset)
        apply()
    }

    fun seekFraction(f: Float) = snapTo(f * maxOffset)

    suspend fun scrollToTop() {
        if (offset > viewport * 3f) snapTo(viewport * 2f)
        scrollableState.animateScrollBy(-offset)
    }

    internal fun clampTo(max: Float) {
        maxOffset = max
        if (offset > max) offset = max
    }

    companion object {
        val Saver = Saver<MasonryState, Float>(save = { it.offset }, restore = { MasonryState(it) })
    }
}

@Composable
fun rememberMasonryState(): MasonryState = rememberSaveable(saver = MasonryState.Saver) { MasonryState(0f) }

private class Lane(val items: List<Clip>, val tops: IntArray, val heights: IntArray, val height: Int) {
    /** 位置 y を含む項目の番号（末尾の余白も1項目として数える） */
    fun indexAt(y: Int): Int {
        var lo = 0
        var hi = tops.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (tops[mid] <= y) lo = mid else hi = mid - 1
        }
        return lo
    }
}

@Composable
fun MasonryGrid(
    items: List<Clip>,
    columns: Int,
    gap: Dp,
    horizontalPadding: Dp,
    bottomPadding: Dp,
    state: MasonryState,
    modifier: Modifier = Modifier,
    itemContent: @Composable (Clip) -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val viewport = constraints.maxHeight
        val gapPx = with(density) { gap.roundToPx() }
        val padPx = with(density) { horizontalPadding.roundToPx() }
        val bottomPx = with(density) { bottomPadding.roundToPx() }
        val colWidth = ((width - padPx * 2 - gapPx * (columns - 1)) / columns).coerceAtLeast(1)

        // 高さは保存済みの縦横比から決まるので、配置は最初に一度で計算できる
        val lanes = remember(items, columns, colWidth, gapPx, bottomPx) {
            val buckets = List(columns) { mutableListOf<Pair<Clip, Int>>() }
            val sums = IntArray(columns)
            items.forEach { c ->
                val h = (colWidth / c.thumbRatio()).roundToInt().coerceAtLeast(1)
                val lane = sums.indices.minBy { sums[it] }
                buckets[lane].add(c to h)
                sums[lane] += h + gapPx
            }
            buckets.map { list ->
                val n = list.size
                val tops = IntArray(n + 1)
                val heights = IntArray(n + 1)
                var y = 0
                list.forEachIndexed { i, (_, h) ->
                    tops[i] = y; heights[i] = h; y += h + gapPx
                }
                tops[n] = y; heights[n] = bottomPx
                Lane(list.map { it.first }, tops, heights, y + bottomPx)
            }
        }
        val maxOffset = max(0, (lanes.maxOfOrNull { it.height } ?: 0) - viewport).toFloat()

        fun position(lane: Lane): Pair<Int, Int> {
            val o = min(min(state.offset, maxOffset).roundToInt(), max(0, lane.height - viewport))
            val i = lane.indexAt(o)
            return i to (o - lane.tops[i])
        }
        // 戻ってきたときもその位置から描けるよう、作り直すときは今の位置で始める
        val listStates = remember(lanes, viewport) {
            lanes.map { l -> position(l).let { (i, off) -> LazyListState(i, off) } }
        }
        state.viewport = viewport
        state.apply = {
            lanes.forEachIndexed { k, l ->
                val (i, off) = position(l)
                listStates[k].requestScrollToItem(i, off)
            }
        }
        LaunchedEffect(lanes, viewport) {
            state.clampTo(maxOffset)
            state.apply()
        }

        Row(
            Modifier.fillMaxSize()
                .scrollable(
                    state.scrollableState, Orientation.Vertical,
                    reverseDirection = true,
                    flingBehavior = ScrollableDefaults.flingBehavior(),
                )
                .padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            val colDp = with(density) { colWidth.toDp() }
            lanes.forEachIndexed { k, lane ->
                LazyColumn(
                    state = listStates[k],
                    userScrollEnabled = false,
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.width(colDp).fillMaxHeight(),
                ) {
                    itemsIndexed(lane.items, key = { _, c -> c.id }) { i, clip ->
                        val h = lane.heights[i]
                        Box(Modifier.fillMaxWidth().height(with(density) { h.toDp() })) { itemContent(clip) }
                    }
                    item(key = "end") { Spacer(Modifier.height(with(density) { bottomPx.toDp() })) }
                }
            }
        }
    }
}
