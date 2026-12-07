package app.bukumaseiri.ui.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bukumaseiri.data.db.Folder
import app.bukumaseiri.ui.AppViewModel
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.FolderEditDialog
import app.bukumaseiri.ui.theme.AppColors
import kotlin.math.roundToInt

private val RowHeight = 60.dp

@Composable
fun FoldersScreen(vm: AppViewModel) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    val counts by vm.folderCounts.collectAsStateWithLifecycle()

    var order by remember { mutableStateOf(folders) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(folders) { if (dragIndex == null) order = folders }

    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Folder?>(null) }
    var deleting by remember { mutableStateOf<Folder?>(null) }

    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    fun target(): Int? = dragIndex?.let { d -> (d + (dragOffset / rowPx).roundToInt()).coerceIn(0, order.lastIndex) }
    fun finishDrag() {
        val d = dragIndex
        val t = target()
        if (d != null && t != null && d != t) {
            order = order.toMutableList().apply { add(t, removeAt(d)) }
            vm.reorderFolders(order.map { it.id })
        }
        dragIndex = null
        dragOffset = 0f
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, "戻る") }
            Text("フォルダ", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { creating = true }) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("作成", fontWeight = FontWeight.Bold)
            }
        }

        if (order.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("フォルダがありません", color = AppColors.sub)
            }
            return@Column
        }

        Column(Modifier.verticalScroll(rememberScrollState(), enabled = dragIndex == null).padding(16.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
                    .border(1.dp, AppColors.line, RoundedCornerShape(14.dp)),
            ) {
                order.forEachIndexed { i, f ->
                    val d = dragIndex
                    val t = target()
                    val shift = when {
                        d == null || t == null -> 0f
                        i == d -> dragOffset
                        d < t && i in (d + 1)..t -> -rowPx
                        d > t && i in t until d -> rowPx
                        else -> 0f
                    }
                    Column(
                        Modifier.zIndex(if (i == d) 1f else 0f)
                            .graphicsLayer { translationY = shift; shadowElevation = if (i == d) 12f else 0f }
                            .background(Color.White),
                    ) {
                        Row(Modifier.fillMaxWidth().height(RowHeight), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(48.dp).pointerInput(f.id) {
                                    detectDragGestures(
                                        onDragStart = { dragIndex = order.indexOfFirst { it.id == f.id }; dragOffset = 0f },
                                        onDrag = { change, amount -> change.consume(); dragOffset += amount.y },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { finishDrag() },
                                    )
                                },
                                contentAlignment = Alignment.Center,
                            ) { Icon(AppIcons.Grip, "並べ替え", tint = Color(0xFF8A91A0), modifier = Modifier.size(20.dp)) }
                            Text(f.emoji, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(f.name, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${counts[f.id] ?: 0}件", fontSize = 13.sp, color = AppColors.sub)
                            IconButton(onClick = { editing = f }) { Icon(AppIcons.Edit, "名前を変更", tint = AppColors.sub, modifier = Modifier.size(20.dp)) }
                            IconButton(onClick = { deleting = f }) { Icon(AppIcons.Trash, "削除", tint = AppColors.danger, modifier = Modifier.size(20.dp)) }
                        }
                        if (i < order.lastIndex) HorizontalDivider(color = Color(0xFFEEF0F3))
                    }
                }
            }
        }
    }

    if (creating) {
        FolderEditDialog(
            title = "フォルダを作成", confirmLabel = "作成",
            onDismiss = { creating = false },
            onConfirm = { name, emoji -> vm.addFolder(name, emoji); creating = false },
        )
    }
    editing?.let { f ->
        FolderEditDialog(
            title = "フォルダを編集", confirmLabel = "保存",
            initialName = f.name, initialEmoji = f.emoji,
            onDismiss = { editing = null },
            onConfirm = { name, emoji -> vm.updateFolder(f.id, name, emoji); editing = null },
        )
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("「${f.name}」を削除しますか？") },
            confirmButton = {
                Button(
                    onClick = { vm.deleteFolder(f.id); deleting = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.danger),
                ) { Text("削除する", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("キャンセル") } },
        )
    }
}
