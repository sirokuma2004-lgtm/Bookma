package app.bukumaseiri.ui.sort

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bukumaseiri.ui.AppViewModel
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.ClipThumb
import app.bukumaseiri.ui.common.FolderEditDialog
import app.bukumaseiri.ui.common.openInX
import app.bukumaseiri.ui.theme.AppColors

/** 未整理を1件ずつ大きく見せて、フォルダをワンタップで振り分ける。 */
@Composable
fun SortScreen(vm: AppViewModel) {
    val unsorted by vm.unsorted.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var skipped by rememberSaveable { mutableStateOf(listOf<Long>()) }
    var done by rememberSaveable { mutableIntStateOf(0) }
    var creating by rememberSaveable { mutableStateOf(false) }

    val remaining = unsorted.filter { it.id !in skipped }
    val current = remaining.firstOrNull()
    val total = done + remaining.size

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.back() }) { Icon(Icons.Default.Close, "整理を終える") }
            Text("未整理を整理", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (current != null) Text("${done + 1} / $total", fontSize = 14.sp, color = AppColors.sub)
        }
        LinearProgressIndicator(
            progress = { if (total == 0) 1f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
            trackColor = Color(0xFFE1E5EC),
            drawStopIndicator = {},
        )

        if (current == null) {
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("整理が終わりました", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { vm.back() }) { Text("ホームへ") }
            }
            return@Column
        }

        Column(Modifier.weight(1f).verticalScroll(remember(current.id) { ScrollState(0) })) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AppColors.line),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().heightIn(max = 300.dp), contentAlignment = Alignment.Center) {
                        ClipThumb(current, Modifier.heightIn(max = 300.dp), shape = RectangleShape)
                    }
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        val name = listOfNotNull(current.authorName, current.authorHandle?.let { "@$it" }).joinToString(" ")
                        if (name.isNotEmpty()) Text(name, fontSize = 13.sp, color = AppColors.sub)
                        current.text?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontSize = 15.sp, lineHeight = 24.sp, maxLines = 4, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            Text(
                "どこに入れますか？", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.sub,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 8.dp),
            )
            val cells: List<Pair<String, (() -> Unit)?>> =
                folders.map { f -> "${f.emoji} ${f.name}" to { vm.move(listOf(current), f.id); done++; Unit } } +
                    ("新しいフォルダ" to null)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 0.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cells.chunked(2).forEachIndexed { row, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEachIndexed { col, (label, action) ->
                            val index = row * 2 + col
                            val hot = index < folders.size && folders[index].id == vm.lastFolderId
                            val isNew = action == null
                            Row(
                                Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (hot) AppColors.accentSoft else if (isNew) Color.Transparent else Color.White)
                                    .border(
                                        if (hot) 2.dp else 1.dp,
                                        if (hot) AppColors.accent else if (isNew) Color(0xFFB9C0CC) else AppColors.field,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clickable { if (action != null) action() else creating = true }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isNew) {
                                    Icon(Icons.Default.Add, null, tint = AppColors.accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    label, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = if (isNew) AppColors.accent else AppColors.ink,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 8.dp)) {
            BottomAction(AppIcons.Trash, "削除", AppColors.danger) { vm.delete(listOf(current)); done++ }
            BottomAction(AppIcons.OpenInX, "Xで開く", AppColors.ink) { openInX(context, current) }
            BottomAction(AppIcons.Later, "あとで", AppColors.ink) { skipped = skipped + current.id; done++ }
        }
    }

    if (creating) {
        val target = unsorted.firstOrNull { it.id !in skipped }
        FolderEditDialog(
            title = "フォルダを作成",
            confirmLabel = "作成して移動",
            onDismiss = { creating = false },
            onConfirm = { name, emoji ->
                creating = false
                if (target != null) { vm.createAndMove(listOf(target), name, emoji); done++ }
            },
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomAction(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 13.sp, color = color)
    }
}
