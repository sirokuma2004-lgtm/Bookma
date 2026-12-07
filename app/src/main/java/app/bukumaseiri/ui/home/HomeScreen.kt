package app.bukumaseiri.ui.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bukumaseiri.data.ClipFilter
import app.bukumaseiri.data.ThumbKind
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.ui.AppViewModel
import app.bukumaseiri.ui.Screen
import app.bukumaseiri.ui.common.AppIcons
import app.bukumaseiri.ui.common.ClipThumb
import app.bukumaseiri.ui.common.FolderPickerSheet
import app.bukumaseiri.ui.theme.AppColors

@Composable
fun HomeScreen(vm: AppViewModel) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    val clips by vm.clips.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val unsortedCount by vm.unsortedCount.collectAsStateWithLifecycle()
    val total by vm.totalCount.collectAsStateWithLifecycle()
    val counts by vm.folderCounts.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    var menuClip by remember { mutableStateOf<Clip?>(null) }
    var pickerFor by remember { mutableStateOf<List<Clip>?>(null) }
    val selecting = selected.isNotEmpty()
    val gridState = rememberMasonryState()
    // フォルダや検索語を変えたら先頭から（詳細画面から戻ったときは位置を保つ）
    var lastListKey by rememberSaveable { mutableStateOf<String?>(null) }
    val listKey = "$filter|$query"
    LaunchedEffect(listKey) {
        if (lastListKey != null && lastListKey != listKey) gridState.snapTo(0f)
        lastListKey = listKey
    }
    val columns by vm.columns.collectAsStateWithLifecycle()
    var columnMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportTo(it) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.importFrom(it) }
    }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = selecting) { vm.clearSelection() }
    BackHandler(enabled = !selecting && query.isNotEmpty()) { vm.query.value = "" }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (selecting) {
                Row(
                    Modifier.fillMaxWidth().background(AppColors.accentSoft).padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { vm.clearSelection() }) { Icon(Icons.Default.Close, "選択を解除") }
                    Text("${selected.size}件を選択中", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.selectAll() }) {
                        Text("すべて選択", fontWeight = FontWeight.Bold, color = AppColors.accentDeep)
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("ブクマ整理", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (clips.any { it.thumbKind == ThumbKind.VIDEO }) {
                        TextButton(onClick = { vm.go(Screen.Reels) }) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("リール", fontWeight = FontWeight.Bold)
                        }
                    }
                    Box {
                        IconButton(onClick = { columnMenu = true }) { Icon(AppIcons.Grid, "列数") }
                        DropdownMenu(expanded = columnMenu, onDismissRequest = { columnMenu = false }) {
                            (1..4).forEach { n ->
                                DropdownMenuItem(
                                    text = { Text("${n}列", fontWeight = if (n == columns) FontWeight.Bold else FontWeight.Normal) },
                                    trailingIcon = { if (n == columns) Icon(Icons.Default.Check, null, tint = AppColors.accent) },
                                    onClick = { vm.setColumns(n); columnMenu = false },
                                )
                            }
                        }
                    }
                    IconButton(onClick = { vm.go(Screen.Folders) }) { Icon(AppIcons.FolderManage, "フォルダを管理") }
                    Box {
                        IconButton(onClick = { moreMenu = true }) { Icon(Icons.Default.MoreVert, "その他") }
                        DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("バックアップを書き出す") },
                                onClick = {
                                    moreMenu = false
                                    val day = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.JAPAN).format(java.util.Date())
                                    exportLauncher.launch("bukumaseiri-$day.json")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("バックアップから読み込む") },
                                onClick = { moreMenu = false; importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.query.value = it },
                    placeholder = { Text("本文・投稿者で検索") },
                    leadingIcon = { Icon(AppIcons.Search, null, tint = AppColors.sub) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Default.Close, "検索をクリア") }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                        unfocusedBorderColor = AppColors.field,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
                FolderChips(
                    filter = filter, total = total, unsorted = unsortedCount,
                    folders = folders.map { Triple(it.id, "${it.emoji} ${it.name}", counts[it.id] ?: 0) },
                    onSelect = { vm.select(it) },
                )
                if (unsortedCount > 0 && filter !is ClipFilter.InFolder && query.isEmpty()) {
                    UnsortedBanner(unsortedCount) { vm.go(Screen.Sort) }
                }
            }

            if (clips.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        when {
                            query.isNotEmpty() -> "見つかりませんでした"
                            total == 0 -> "Xの共有ボタンから「ブクマ整理」を選ぶと、\nここに保存されます"
                            else -> "このフォルダは空です"
                        },
                        color = AppColors.sub,
                    )
                }
            } else {
                val gap = when (columns) { 1 -> 10.dp; 2 -> 8.dp; 3 -> 6.dp; else -> 4.dp }
                ScrollbarBox(gridState, Modifier.weight(1f).padding(top = 4.dp)) {
                MasonryGrid(
                    items = clips,
                    columns = columns,
                    gap = gap,
                    horizontalPadding = 12.dp,
                    bottomPadding = if (selecting) 96.dp else 24.dp,
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                ) { clip ->
                        ClipCard(
                            clip = clip,
                            selecting = selecting,
                            selected = clip.id in selected,
                            onClick = {
                                if (selecting) vm.toggle(clip.id) else vm.go(Screen.Detail(clip.id))
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (selecting) vm.toggle(clip.id) else menuClip = clip
                            },
                        )
                }
                // トップへ戻る
                val showTop by remember { derivedStateOf { gridState.offset > gridState.viewport * 1.5f } }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showTop,
                    enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut(),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 28.dp, bottom = if (selecting) 92.dp else 20.dp),
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            scope.launch { gridState.scrollToTop() }
                        },
                        containerColor = Color.White,
                        contentColor = AppColors.ink,
                    ) { Icon(Icons.Default.KeyboardArrowUp, "トップへ戻る") }
                }
                }
            }
        }

        if (selecting) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.White)
                    .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { pickerFor = vm.selectedClips() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { BarLabel(AppIcons.Folder, "移動") }
                OutlinedButton(
                    onClick = { vm.refetch(vm.selectedClips()); vm.clearSelection() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { BarLabel(AppIcons.Refresh, "再取得", AppColors.ink) }
                OutlinedButton(
                    onClick = { vm.delete(vm.selectedClips()); vm.clearSelection() },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.dangerLine),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { BarLabel(AppIcons.Trash, "削除", AppColors.danger) }
            }
        }

        menuClip?.let { clip ->
            ClipMenuOverlay(
                clip = clip,
                folders = folders,
                onDismiss = { menuClip = null },
                onMove = { vm.move(listOf(clip), it); menuClip = null },
                onCreateFolder = { menuClip = null; pickerFor = listOf(clip) },
                onSelect = { vm.toggle(clip.id); menuClip = null },
                onDelete = { vm.delete(listOf(clip)); menuClip = null },
            )
        }
    }

    pickerFor?.let { targets ->
        FolderPickerSheet(
            folders = folders,
            current = targets.singleOrNull()?.folderId,
            markCurrent = targets.size == 1,
            onPick = { vm.move(targets, it); vm.clearSelection(); pickerFor = null },
            onCreate = { name, emoji -> vm.createAndMove(targets, name, emoji); vm.clearSelection(); pickerFor = null },
            onDismiss = { pickerFor = null },
        )
    }
}

@Composable
private fun BarLabel(icon: ImageVector, text: String, color: Color = Color.Unspecified) {
    Icon(icon, null, modifier = Modifier.size(20.dp), tint = if (color == Color.Unspecified) androidx.compose.material3.LocalContentColor.current else color)
    Spacer(Modifier.width(6.dp))
    Text(text, fontWeight = FontWeight.Bold, color = color)
}

@Composable
private fun FolderChips(
    filter: ClipFilter,
    total: Int,
    unsorted: Int,
    folders: List<Triple<Long, String, Int>>,
    onSelect: (ClipFilter) -> Unit,
) {
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = Color.White,
        selectedContainerColor = AppColors.accent,
        selectedLabelColor = Color.White,
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(filter == ClipFilter.All, { onSelect(ClipFilter.All) }, { ChipText("すべて", total) },
                colors = colors, shape = RoundedCornerShape(18.dp))
        }
        item {
            FilterChip(filter == ClipFilter.Unsorted, { onSelect(ClipFilter.Unsorted) }, { ChipText("未整理", unsorted) },
                colors = colors, shape = RoundedCornerShape(18.dp))
        }
        items(folders, key = { it.first }) { (id, label, n) ->
            FilterChip(filter == ClipFilter.InFolder(id), { onSelect(ClipFilter.InFolder(id)) }, { ChipText(label, n) },
                colors = colors, shape = RoundedCornerShape(18.dp))
        }
    }
}

@Composable
private fun ChipText(label: String, n: Int) {
    Text(label, fontSize = 14.sp)
    Spacer(Modifier.width(6.dp))
    Text("$n", fontSize = 12.sp, modifier = Modifier.padding(top = 1.dp))
}

@Composable
private fun UnsortedBanner(count: Int, onSort: () -> Unit) {
    Surface(
        color = AppColors.warnSoft,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.Inbox, null, tint = AppColors.warn)
            Spacer(Modifier.width(12.dp))
            Text("未整理が $count 件あります", fontWeight = FontWeight.Bold, color = AppColors.warnDeep, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Button(
                onClick = onSort,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.warn),
            ) { Text("整理する", fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipCard(
    clip: Clip,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.fillMaxSize().clip(shape).background(Color.White)
            .then(if (selected) Modifier.border(3.dp, AppColors.accent, shape) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        ClipThumb(clip, Modifier.fillMaxSize(), shape = RectangleShape)
        if (selecting) {
            Box(
                Modifier.padding(8.dp).size(26.dp)
                    .background(if (selected) AppColors.accent else Color.White.copy(alpha = 0.9f), CircleShape)
                    .border(if (selected) 0.dp else 2.dp, Color(0xFF8A91A0), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Default.Check, "選択中", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
