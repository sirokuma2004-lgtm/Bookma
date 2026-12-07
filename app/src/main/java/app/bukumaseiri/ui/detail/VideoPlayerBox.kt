package app.bukumaseiri.ui.detail

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.ClipThumb
import kotlinx.coroutines.delay

private const val SKIP_MS = 10_000L

private sealed interface VideoState {
    data object Loading : VideoState
    data class Ready(val url: String) : VideoState
    data object Failed : VideoState
}

/**
 * 詳細画面の動画。動画URLは保存していないので、開いたときに取得元へ問い合わせる。
 * 再生ボタンでその場（小さいまま）で再生し、操作バーの全画面ボタンで全画面と切り替える。
 * 全画面と小窓は同じプレイヤーを使うので、切り替えても再生位置は途切れない。
 */
@Composable
fun VideoPlayerBox(clip: Clip, loadUrl: suspend () -> String?) {
    var state by remember(clip.id) { mutableStateOf<VideoState>(VideoState.Loading) }
    var started by remember(clip.id) { mutableStateOf(false) }
    var fullscreen by remember(clip.id) { mutableStateOf(false) }
    LaunchedEffect(clip.id) {
        state = loadUrl()?.let { VideoState.Ready(it) } ?: VideoState.Failed
    }
    val ratio = (if (clip.aspect > 0f) clip.aspect else 16f / 9f).coerceIn(0.56f, 2.0f)
    val s = state

    Box(
        Modifier.heightIn(max = 520.dp).aspectRatio(ratio).background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        if (started && s is VideoState.Ready) {
            val player = rememberClipPlayer(s.url)
            if (!fullscreen) {
                SkippablePlayer(player, fullscreen = false, onFullscreen = { fullscreen = it })
            }
            if (fullscreen) {
                FullscreenPlayer(player, onExit = { fullscreen = false })
            }
        } else {
            ClipThumb(clip, Modifier.fillMaxSize(), shape = RectangleShape)
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f))
                    .clickable(enabled = s is VideoState.Ready) { started = true },
                contentAlignment = Alignment.Center,
            ) {
                when (s) {
                    VideoState.Loading -> CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
                    is VideoState.Ready -> Box(
                        Modifier.size(64.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("▶", color = Color.White, fontSize = 26.sp) }
                    VideoState.Failed -> Text(
                        "再生できませんでした", color = Color.White, fontSize = 14.sp,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun rememberClipPlayer(url: String): ExoPlayer {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(SKIP_MS)
            .setSeekForwardIncrementMs(SKIP_MS)
            .build().apply {
                setMediaItem(MediaItem.fromUri(url))
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
                prepare()
            }
    }
    // 画面を離れたら止め、詳細画面を閉じたら解放する
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) player.pause() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            player.release()
        }
    }
    return player
}

/** 全画面。システムバーを隠す。向きは右上のボタンで手動で切り替える。 */
@Composable
private fun FullscreenPlayer(player: ExoPlayer, onExit: () -> Unit) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val before = activity?.requestedOrientation
        onDispose {
            activity?.requestedOrientation = before ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    Dialog(
        onDismissRequest = onExit,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            window?.let {
                it.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                val c = WindowCompat.getInsetsController(it, it.decorView)
                c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                c.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose { }
        }
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        var controls by remember { mutableStateOf(true) }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            SkippablePlayer(player, fullscreen = true, onFullscreen = { if (!it) onExit() }, onControls = { controls = it })
            AnimatedVisibility(
                visible = controls,
                enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp),
            ) {
                IconButton(
                    onClick = {
                        activity?.requestedOrientation =
                            if (landscape) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                ) { Icon(AppIcons.Rotate, if (landscape) "縦向きにする" else "横向きにする", tint = Color.White) }
            }
        }
    }
}

/** プレイヤー本体。左右のダブルタップで10秒戻し・送り、1回タップで操作バーの表示切り替え。 */
@OptIn(UnstableApi::class)
@SuppressLint("ClickableViewAccessibility")
@Composable
private fun SkippablePlayer(
    player: ExoPlayer,
    fullscreen: Boolean,
    onFullscreen: (Boolean) -> Unit,
    onControls: (Boolean) -> Unit = {},
) {
    var flashLeft by remember { mutableStateOf(false) }
    var flashSeconds by remember { mutableIntStateOf(0) }
    var flashTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(flashTick) {
        if (flashTick > 0) { delay(800); flashSeconds = 0 }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    setShowPreviousButton(false)
                    setShowNextButton(false)
                    setFullscreenButtonState(fullscreen)
                    setFullscreenButtonClickListener { onFullscreen(it) }
                    setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { v -> onControls(v == View.VISIBLE) })
                    val view = this
                    val detector = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
                        override fun onDown(e: MotionEvent) = true
                        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                            if (view.isControllerFullyVisible) view.hideController() else view.showController()
                            return true
                        }
                        override fun onDoubleTap(e: MotionEvent): Boolean {
                            val left = e.x < view.width / 2f
                            if (left) player.seekBack() else player.seekForward()
                            if (flashLeft != left) flashSeconds = 0
                            flashLeft = left
                            flashSeconds += (SKIP_MS / 1000).toInt()
                            flashTick++
                            return true
                        }
                    })
                    setOnTouchListener { _, ev -> detector.onTouchEvent(ev) }
                }
            },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        // 叩いた側を示す表示（タッチは受けない）
        AnimatedVisibility(
            visible = flashSeconds > 0,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.5f)
                .align(if (flashLeft) Alignment.CenterStart else Alignment.CenterEnd),
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    Color.White.copy(alpha = 0.12f),
                    if (flashLeft) RoundedCornerShape(topEnd = 400.dp, bottomEnd = 400.dp)
                    else RoundedCornerShape(topStart = 400.dp, bottomStart = 400.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (flashLeft) "« ${flashSeconds}秒" else "${flashSeconds}秒 »",
                    color = Color.White, fontSize = if (fullscreen) 18.sp else 14.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
