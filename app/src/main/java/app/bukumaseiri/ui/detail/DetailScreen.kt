package app.bukumaseiri.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bukumaseiri.data.ThumbKind
import app.bukumaseiri.ui.AppViewModel
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.ClipThumb
import app.bukumaseiri.ui.common.FolderPickerSheet
import app.bukumaseiri.ui.common.openInX
import app.bukumaseiri.ui.common.savedDate
import app.bukumaseiri.ui.theme.AppColors

@Composable
fun DetailScreen(vm: AppViewModel, id: Long) {
    val clip by remember(id) { vm.repo.observe(id) }.collectAsState(initial = null)
    val folders by vm.folders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.back() }) { Icon(AppIcons.Back, "戻る") }
            Spacer(Modifier.weight(1f))
            clip?.let { c ->
                TextButton(onClick = { vm.refetch(listOf(c)) }) {
                    Icon(AppIcons.Refresh, null, tint = AppColors.ink, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("再取得", color = AppColors.ink)
                }
                TextButton(onClick = { openInX(context, c) }) {
                    Icon(AppIcons.OpenInX, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Xで開く", fontWeight = FontWeight.Bold)
                }
            }
        }
        val c = clip ?: return@Column

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().background(Color(0xFFF1F2F5)), contentAlignment = Alignment.Center) {
                if (c.thumbKind == ThumbKind.VIDEO) {
                    VideoPlayerBox(c, loadUrl = { vm.repo.videoUrl(c) })
                } else {
                    ClipThumb(c, Modifier.heightIn(max = 520.dp), shape = RectangleShape)
                }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                c.authorName?.let { Text(it, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                c.authorHandle?.let { Text("@$it", fontSize = 13.sp, color = AppColors.sub) }
                c.text?.takeIf { it.isNotBlank() }?.let {
                    SelectionContainer {
                        Text(it, fontSize = 15.sp, lineHeight = 26.sp, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                Text("${savedDate(c.createdAt)}に保存", fontSize = 12.sp, color = AppColors.sub, modifier = Modifier.padding(top = 12.dp))
            }
        }

        HorizontalDivider(color = Color(0xFFEEF0F3))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val folder = folders.firstOrNull { it.id == c.folderId }
            OutlinedButton(
                onClick = { picking = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Text(folder?.let { "${it.emoji} ${it.name}" } ?: "📥 未整理",
                    color = AppColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(AppIcons.Down, null, tint = AppColors.sub, modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { vm.delete(listOf(c)); vm.back() },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AppColors.dangerLine),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier.size(48.dp),
            ) { Icon(AppIcons.Trash, "削除", tint = AppColors.danger, modifier = Modifier.size(20.dp)) }
        }
    }

    if (picking) {
        val c = clip
        if (c != null) {
            FolderPickerSheet(
                folders = folders,
                current = c.folderId,
                markCurrent = true,
                onPick = { if (it != c.folderId) vm.move(listOf(c), it); picking = false },
                onCreate = { name, emoji -> vm.createAndMove(listOf(c), name, emoji); picking = false },
                onDismiss = { picking = false },
            )
        }
    }
}
