package app.bukumaseiri.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.data.db.Folder
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.ClipThumb
import app.bukumaseiri.ui.theme.AppColors

/** 長押しメニュー。背景を暗くし、サムネイルを大きく出して、下に操作シートを出す。 */
@Composable
fun ClipMenuOverlay(
    clip: Clip,
    folders: List<Folder>,
    onDismiss: () -> Unit,
    onMove: (Long?) -> Unit,
    onCreateFolder: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val none = remember { MutableInteractionSource() }
    Column(
        Modifier.fillMaxSize().background(AppColors.scrim)
            .clickable(interactionSource = none, indication = null, onClick = onDismiss),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().statusBarsPadding().padding(horizontal = 36.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ClipThumb(
                clip,
                Modifier.weight(1f, fill = false).heightIn(max = 420.dp)
                    .shadow(16.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
            )
            val name = listOfNotNull(clip.authorName, clip.authorHandle?.let { "@$it" }).joinToString(" ")
            if (name.isNotEmpty() || !clip.text.isNullOrBlank()) {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    if (name.isNotEmpty()) Text(name, color = Color(0xFFD5D8DF), fontSize = 13.sp)
                    clip.text?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = Color.White, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth().clickable(interactionSource = none, indication = null) {},
        ) {
            Column(Modifier.navigationBarsPadding().padding(top = 8.dp, bottom = 16.dp)) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).size(36.dp, 4.dp)
                        .background(Color(0xFFC6CBD4), RoundedCornerShape(2.dp)),
                )
                Text(
                    "移動先", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.sub,
                    modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp),
                )
                val colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppColors.accent,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        val on = clip.folderId == null
                        FilterChip(on, { if (!on) onMove(null) }, { Text("📥 未整理") }, colors = colors,
                            leadingIcon = if (on) { { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) } } else null,
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.height(40.dp))
                    }
                    items(folders, key = { it.id }) { f ->
                        val on = clip.folderId == f.id
                        FilterChip(on, { if (!on) onMove(f.id) }, { Text("${f.emoji} ${f.name}") }, colors = colors,
                            leadingIcon = if (on) { { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) } } else null,
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.height(40.dp))
                    }
                    item {
                        FilterChip(false, onCreateFolder, { Text("新しいフォルダ") },
                            leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(16.dp)) },
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.height(40.dp))
                    }
                }
                HorizontalDivider(Modifier.padding(top = 16.dp), color = Color(0xFFEEF0F3))
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Action(AppIcons.Select, "選択", AppColors.ink, onSelect)
                    Action(AppIcons.Trash, "削除", AppColors.danger, onDelete)
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Action(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).height(68.dp).clip16().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = color)
    }
}

private fun Modifier.clip16() = this.clip(RoundedCornerShape(12.dp))
