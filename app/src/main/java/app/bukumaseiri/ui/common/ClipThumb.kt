package app.bukumaseiri.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bukumaseiri.data.FetchState
import app.bukumaseiri.data.ThumbKind
import app.bukumaseiri.data.db.Clip
import coil.compose.AsyncImage

/**
 * サムネイルのみのタイル。元画像の縦横比を保ち（極端な縦長・横長だけ丸める）、
 * 動画には再生マーク、複数枚の投稿には枚数バッジを重ねる。
 */
@Composable
fun ClipThumb(clip: Clip, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val ratio = clip.thumbRatio()
    Box(
        modifier
            .aspectRatio(ratio)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (clip.thumbUrl != null) {
            AsyncImage(
                model = clip.thumbUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // 画像がないときは、状態と投稿者IDを代わりに表示する
            val handle = clip.authorHandle?.let { "@$it" }
            val label = when (clip.fetchState) {
                FetchState.PENDING -> "取得中…"
                FetchState.UNAVAILABLE -> "取得できない投稿" + (handle?.let { "\n$it" } ?: "")
                else -> handle ?: "投稿 ${clip.tweetId}"
            }
            Text(
                label,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Center).padding(12.dp),
            )
        }

        if (clip.thumbKind == ThumbKind.VIDEO) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("▶", color = Color.White, fontSize = 20.sp)
            }
        }

        if (clip.mediaCount > 1) {
            Text(
                "${clip.mediaCount}枚",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

/** サムネイルの 幅÷高さ。不明は 1.5、極端な縦長・横長は丸める（一覧の配置計算でも同じ値を使う） */
fun Clip.thumbRatio(): Float = (if (aspect > 0f) aspect else 1.5f).coerceIn(0.56f, 2.0f)
