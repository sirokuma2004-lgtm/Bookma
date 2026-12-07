package app.bukumaseiri.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bukumaseiri.data.ClipRepository
import app.bukumaseiri.data.SaveResult
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.data.db.Folder
import app.bukumaseiri.ui.common.ClipThumb
import app.bukumaseiri.ui.theme.AppColors
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private sealed interface ShareState {
    data object Saving : ShareState
    data class Saved(val id: Long, val alreadySaved: Boolean) : ShareState
    data object NotXPost : ShareState
}

/**
 * 共有直後に出す、保存先フォルダの選択シート。
 * クリップ自体は開いた時点で保存済みで、選ばずに閉じても「未整理」のまま残る。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(repo: ClipRepository, text: String, onDone: () -> Unit) {
    var state by remember { mutableStateOf<ShareState>(ShareState.Saving) }

    LaunchedEffect(text) {
        state = when (val r = repo.saveFromShare(text)) {
            is SaveResult.Saved -> ShareState.Saved(r.id, r.alreadySaved)
            SaveResult.NotXPost -> ShareState.NotXPost
        }
    }

    val saved = state as? ShareState.Saved
    val clipFlow = remember(saved?.id) { saved?.let { repo.observe(it.id) } ?: flowOf<Clip?>(null) }
    val clip by clipFlow.collectAsStateWithLifecycle(initialValue = null)
    val folders by repo.folders.collectAsStateWithLifecycle(initialValue = emptyList())
    val topIds by repo.topFolderIds.collectAsStateWithLifecycle(initialValue = emptyList())

    var newName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun moveAndClose(folderId: Long?) {
        val id = saved?.id ?: return
        repo.moveClip(id, folderId)
        onDone()
    }
    fun createAndSave() {
        if (newName.isBlank() || saved == null) return
        scope.launch { moveAndClose(repo.createFolder(newName, "📁")) }
    }

    ModalBottomSheet(onDismissRequest = onDone, sheetState = sheetState, containerColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        ) {
            if (state == ShareState.NotXPost) {
                Text("Xの投稿のURLではありません", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                CloseRow(onDone)
                return@Column
            }

            Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                val c = clip
                if (c != null) ClipThumb(c, Modifier.size(56.dp), shape = RoundedCornerShape(10.dp))
                else Spacer(Modifier.size(56.dp).background(Color(0xFFEEF0F3), RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, null, tint = Color(0xFF2F9E6E), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (saved?.alreadySaved == true) "保存済みです" else "クリップしました",
                            fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    val sub = listOfNotNull(c?.authorHandle?.let { "@$it" }, c?.text?.takeIf { it.isNotBlank() }).joinToString(" ・ ")
                    if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = AppColors.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            val current = clip?.folderId
            val top: List<Folder> = (topIds.mapNotNull { id -> folders.firstOrNull { it.id == id } } + folders)
                .distinctBy { it.id }.take(3)
            val rest = folders.filter { f -> top.none { it.id == f.id } }

            if (top.isNotEmpty()) {
                Label("よく使うフォルダ")
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    top.forEach { f ->
                        val on = current == f.id
                        Surface(
                            onClick = { moveAndClose(f.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (on) AppColors.accentSoft else Color.White,
                            border = BorderStroke(if (on) 2.dp else 1.dp, if (on) AppColors.accent else AppColors.field),
                            modifier = Modifier.weight(1f).height(72.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(f.emoji, fontSize = 20.sp)
                                Text(f.name, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp))
                            }
                        }
                    }
                    repeat(3 - top.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (rest.isNotEmpty()) {
                Label("すべてのフォルダ")
                rest.forEach { f ->
                    Row(
                        Modifier.fillMaxWidth().clickable { moveAndClose(f.id) }.height(48.dp).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(f.emoji, fontSize = 17.sp)
                        Spacer(Modifier.width(14.dp))
                        Text(f.name, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (current == f.id) Icon(Icons.Default.Check, "現在のフォルダ", tint = AppColors.accent)
                    }
                }
            }

            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text("＋ 新しいフォルダを作って保存") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { createAndSave() }),
                trailingIcon = {
                    if (newName.isNotBlank()) IconButton(onClick = { createAndSave() }) {
                        Icon(Icons.Default.Check, "作成して保存", tint = AppColors.accent)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFFB9C0CC)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp),
            )
            CloseRow(onDone)
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.sub,
        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp))
}

@Composable
private fun CloseRow(onDone: () -> Unit) {
    HorizontalDivider(Modifier.padding(top = 14.dp), color = Color(0xFFEEF0F3))
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEEF0F3), contentColor = AppColors.ink),
        ) { Text("閉じる", fontWeight = FontWeight.Bold) }
    }
}
