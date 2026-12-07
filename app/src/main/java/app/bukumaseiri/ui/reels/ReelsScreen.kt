package app.bukumaseiri.ui.reels

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.bukumaseiri.data.ThumbKind
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.ui.AppViewModel
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.ClipThumb
import app.bukumaseiri.ui.common.FolderPickerSheet
import app.bukumaseiri.ui.common.openInX
import kotlinx.coroutines.delay

private const val SKIP_MS = 10_000L
/** 取得に失敗した印 */
private const val FAILED = ""

/**
 * 動画のブックマークを縦スワイプで1本ずつ流す。
 * プレイヤーは1つを使い回し、動画URLは表示中と次の1本だけ先に取りに行く。
 */
@OptIn(UnstableApi::class)
@Composable
fun ReelsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val folders by vm.folders.collectAsStateWithLifecycle()

    // 開いた時点の一覧から動画だけを取り出す（途中で並びが変わらないように）
    val items = remember { mutableStateListOf<Clip>().apply { addAll(vm.clips.value.filter { it.thumbKind == ThumbKind.VIDEO }) } }
    val urls = remember { mutableStateMapOf<Long, String>() }
    val pager = rememberPagerState { items.size }

    // システムバーを隠す
    val activity = context.findActivity()
    DisposableEffect(activity) {
        val w = activity?.window
        val c = w?.let { WindowCompat.getInsetsController(it, it.decorView) }
        c?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { c?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    val player = remember {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(SKIP_MS)
            .setSeekForwardIncrementMs(SKIP_MS)
            .build().apply { repeatMode = Player.REPEAT_MODE_ONE }
    }
    var paused by remember { mutableStateOf(false) }
    var rendered by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) { player.pause(); paused = true } }
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() { rendered = true }
        }
        lifecycle.addObserver(observer)
        player.addListener(listener)
        onDispose {
            lifecycle.removeObserver(observer)
            player.release()
        }
    }

    val page = pager.settledPage
    val current = items.getOrNull(page)

    // 表示中と次の1本の動画URLを取りに行く
    LaunchedEffect(page, items.size) {
        for (i in page..page + 1) {
            val c = items.getOrNull(i) ?: continue
            if (c.id !in urls) urls[c.id] = vm.repo.videoUrl(c) ?: FAILED
        }
    }
    // ページが決まったら、その動画を流す
    val currentUrl = current?.let { urls[it.id] }
    LaunchedEffect(current?.id, currentUrl) {
        rendered = false
        paused = false
        if (currentUrl.isNullOrEmpty()) {
            player.stop()
        } else {
            player.setMediaItem(MediaItem.fromUri(currentUrl))
            player.prepare()
            player.play()
        }
    }

    // 再生位置（下端の細いバー）
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(player) {
        while (true) {
            val d = player.duration
            progress = if (d > 0) (player.currentPosition.toFloat() / d).coerceIn(0f, 1f) else 0f
            delay(200)
        }
    }

    // ダブルタップの手応え
    var flashLeft by remember { mutableStateOf(false) }
    var flashSeconds by remember { mutableIntStateOf(0) }
    var flashTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(flashTick) { if (flashTick > 0) { delay(800); flashSeconds = 0 } }

    var picking by remember { mutableStateOf<Clip?>(null) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (items.isEmpty()) {
            Text("動画のブックマークがありません", color = Color.White, modifier = Modifier.align(Alignment.Center))
        }
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { items[it].id }) { i ->
            val clip = items[i]
            val isCurrent = i == page
            Box(Modifier.fillMaxSize()) {
                if (isCurrent && !urls[clip.id].isNullOrEmpty()) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                setShutterBackgroundColor(android.graphics.Color.BLACK)
                                this.player = player
                            }
                        },
                        onRelease = { it.player = null },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // 最初のコマが出るまではサムネイルを見せる
                if (!(isCurrent && rendered)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ClipThumb(clip, Modifier.fillMaxWidth(), shape = RectangleShape)
                        when {
                            urls[clip.id] == FAILED -> Text(
                                "再生できませんでした", color = Color.White, fontSize = 14.sp,
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                            isCurrent -> CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
                        }
                    }
                }
                // タップ操作の受け口（縦スワイプはページ送りに通す）
                Box(
                    Modifier.fillMaxSize().pointerInput(clip.id) {
                        detectTapGestures(
                            onTap = {
                                if (player.isPlaying) { player.pause(); paused = true } else { player.play(); paused = false }
                            },
                            onDoubleTap = { o ->
                                val left = o.x < size.width / 2f
                                if (left) player.seekBack() else player.seekForward()
                                if (flashLeft != left) flashSeconds = 0
                                flashLeft = left
                                flashSeconds += (SKIP_MS / 1000).toInt()
                                flashTick++
                            },
                        )
                    },
                )
                ClipInfo(clip, Modifier.align(Alignment.BottomStart))
            }
        }

        if (paused && current != null) {
            Box(
                Modifier.align(Alignment.Center).size(72.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
        }

        AnimatedVisibility(
            visible = flashSeconds > 0,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.5f).align(if (flashLeft) Alignment.CenterStart else Alignment.CenterEnd),
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    Color.White.copy(alpha = 0.12f),
                    if (flashLeft) RoundedCornerShape(topEnd = 400.dp, bottomEnd = 400.dp)
                    else RoundedCornerShape(topStart = 400.dp, bottomStart = 400.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (flashLeft) "« ${flashSeconds}秒" else "${flashSeconds}秒 »", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        IconButton(
            onClick = { vm.back() },
            modifier = Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(8.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape),
        ) { Icon(Icons.Default.Close, "閉じる", tint = Color.White) }

        if (items.isNotEmpty()) {
            Text(
                "${page + 1} / ${items.size}", color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }

        current?.let { clip ->
            Column(
                Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(end = 8.dp, bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val folder = folders.firstOrNull { it.id == clip.folderId }
                SideButton(null, folder?.emoji ?: "📥", folder?.name ?: "未整理") { picking = clip }
                SideButton(AppIcons.OpenInX, null, "Xで開く") { player.pause(); paused = true; openInX(context, clip) }
                SideButton(AppIcons.Trash, null, "削除") {
                    val idx = items.indexOfFirst { it.id == clip.id }
                    vm.delete(listOf(clip))
                    if (idx >= 0) items.removeAt(idx)
                    if (items.isEmpty()) vm.back()
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().safeDrawingPadding().height(3.dp),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
    }

    picking?.let { clip ->
        FolderPickerSheet(
            folders = folders,
            current = clip.folderId,
            markCurrent = true,
            onPick = { fid ->
                if (fid != clip.folderId) {
                    vm.move(listOf(clip), fid)
                    val idx = items.indexOfFirst { it.id == clip.id }
                    if (idx >= 0) items[idx] = clip.copy(folderId = fid)
                }
                picking = null
            },
            onCreate = { name, emoji -> vm.createAndMove(listOf(clip), name, emoji); picking = null },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun ClipInfo(clip: Clip, modifier: Modifier) {
    val name = listOfNotNull(clip.authorName, clip.authorHandle?.let { "@$it" }).joinToString(" ")
    val text = clip.text?.takeIf { it.isNotBlank() }
    if (name.isEmpty() && text == null) return
    Column(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))))
            .safeDrawingPadding()
            .padding(start = 16.dp, end = 88.dp, top = 40.dp, bottom = 20.dp),
    ) {
        if (name.isNotEmpty()) Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        text?.let {
            Text(it, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun SideButton(icon: ImageVector?, emoji: String?, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape),
        ) {
            if (icon != null) Icon(icon, label, tint = Color.White, modifier = Modifier.size(24.dp))
            else Text(emoji.orEmpty(), fontSize = 20.sp)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(64.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
