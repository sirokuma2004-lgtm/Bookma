package app.bukumaseiri.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val ThumbHeight = 56.dp

/**
 * 一覧の右側にスクロールバーを出す。スクロール中と直後だけ見え、つまみをドラッグすると一気に移動できる。
 * つまみ以外への操作は一覧にそのまま通す。
 */
@Composable
fun ScrollbarBox(state: MasonryState, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val density = LocalDensity.current
    val thumbPx = with(density) { ThumbHeight.toPx() }
    val hitPad = with(density) { 20.dp.toPx() }
    val hitWidth = with(density) { 36.dp.toPx() }

    var height by remember { mutableIntStateOf(0) }
    var width by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }

    val track = (height - thumbPx).coerceAtLeast(1f)
    val thumbY = state.fraction * track

    LaunchedEffect(state.isScrolling, dragging) {
        if (state.isScrolling || dragging) active = true else { delay(1500); active = false }
    }
    val shown by animateFloatAsState(if (active && state.canScroll) 1f else 0f, label = "scrollbar")
    val thumbWidth by animateDpAsState(if (dragging) 10.dp else 5.dp, label = "thumbWidth")
    val cur by rememberUpdatedState(thumbY to shown)

    Box(
        modifier
            .onSizeChanged { height = it.height; width = it.width }
            .pointerInput(state) {
                awaitEachGesture {
                    // 一覧より先に見て、つまみに触れたときだけ横取りする
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val (y0, alphaNow) = cur
                    val onThumb = alphaNow > 0.5f &&
                        down.position.x >= width - hitWidth &&
                        down.position.y in (y0 - hitPad)..(y0 + thumbPx + hitPad)
                    if (!onThumb) return@awaitEachGesture
                    down.consume()
                    val grab = (down.position.y - y0).coerceIn(0f, thumbPx)
                    dragging = true
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        ch.consume()
                        if (!ch.pressed) break
                        state.seekFraction(((ch.position.y - grab) / track).coerceIn(0f, 1f))
                    }
                    dragging = false
                }
            },
    ) {
        content()
        Box(
            Modifier.align(Alignment.TopEnd)
                .offset { IntOffset(0, thumbY.roundToInt()) }
                .padding(end = 3.dp)
                .alpha(shown)
                .size(thumbWidth, ThumbHeight)
                .background(if (dragging) Color(0xCC3B5BDB) else Color(0x995B6170), RoundedCornerShape(5.dp)),
        )
    }
}
