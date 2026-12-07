package app.bukumaseiri.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bukumaseiri.ui.detail.DetailScreen
import app.bukumaseiri.ui.folders.FoldersScreen
import app.bukumaseiri.ui.home.HomeScreen
import app.bukumaseiri.ui.reels.ReelsScreen
import app.bukumaseiri.ui.sort.SortScreen
import app.bukumaseiri.ui.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.events.collect { e ->
            snackbar.currentSnackbarData?.dismiss()
            launch {
                val r = snackbar.showSnackbar(
                    e.text,
                    actionLabel = if (e.undo != null) "元に戻す" else null,
                    duration = SnackbarDuration.Short,
                )
                if (r == SnackbarResult.ActionPerformed) e.undo?.invoke()
            }
        }
    }
    BackHandler(enabled = vm.stack.size > 1) { vm.back() }

    val selected by vm.selected.collectAsStateWithLifecycle()
    val screen = vm.stack.last()
    val holder = rememberSaveableStateHolder()

    Box(Modifier.fillMaxSize().background(AppColors.bg)) {
        holder.SaveableStateProvider(screen.toString()) {
            if (screen == Screen.Home) {
                HomeScreen(vm)
            } else if (screen == Screen.Reels) {
                ReelsScreen(vm)
            } else {
                // ステータスバー・ノッチ・ナビゲーションバーを避ける
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    when (screen) {
                        Screen.Sort -> SortScreen(vm)
                        Screen.Folders -> FoldersScreen(vm)
                        is Screen.Detail -> DetailScreen(vm, screen.id)
                        Screen.Home, Screen.Reels -> Unit
                    }
                }
            }
        }
        // 下部にボタンが並ぶ画面では、その上に出す
        val lift = if ((screen == Screen.Home && selected.isNotEmpty()) || screen == Screen.Sort || screen is Screen.Detail) 84.dp else 8.dp
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = lift))
    }
}
