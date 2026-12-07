package app.bukumaseiri.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bukumaseiri.data.db.Folder
import app.bukumaseiri.ui.theme.AppColors

/** 移動先を選ぶシート。current は今のフォルダ（null は未整理、選択中の複数件なら指定しない）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPickerSheet(
    folders: List<Folder>,
    current: Long?,
    markCurrent: Boolean,
    onPick: (Long?) -> Unit,
    onCreate: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                "移動先",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            FolderRow("📥", "未整理", markCurrent && current == null) { onPick(null) }
            folders.forEach { f -> FolderRow(f.emoji, f.name, markCurrent && current == f.id) { onPick(f.id) } }
            Row(
                Modifier.fillMaxWidth().clickable { creating = true }.height(52.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Add, null, tint = AppColors.accent)
                Spacer(Modifier.width(14.dp))
                Text("新しいフォルダ", color = AppColors.accent, fontSize = 16.sp)
            }
        }
    }
    if (creating) {
        FolderEditDialog(
            title = "フォルダを作成",
            confirmLabel = "作成して移動",
            onDismiss = { creating = false },
            onConfirm = { name, emoji -> creating = false; onCreate(name, emoji) },
        )
    }
}

@Composable
private fun FolderRow(emoji: String, name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).height(52.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 18.sp)
        Spacer(Modifier.width(14.dp))
        Text(
            name,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) AppColors.accent else Color.Unspecified,
        )
        if (selected) Icon(Icons.Default.Check, "現在のフォルダ", tint = AppColors.accent)
    }
}

@Composable
fun FolderEditDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialEmoji: String = "📁",
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var emoji by remember { mutableStateOf(initialEmoji) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    emoji, { emoji = it.take(2) },
                    label = { Text("絵文字") }, singleLine = true, modifier = Modifier.width(84.dp),
                )
                OutlinedTextField(
                    name, { name = it },
                    label = { Text("名前") }, singleLine = true, modifier = Modifier.weight(1f),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, emoji) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}
