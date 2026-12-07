package app.bukumaseiri.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.bukumaseiri.App
import app.bukumaseiri.data.ClipFilter
import app.bukumaseiri.data.db.Clip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data object Sort : Screen
    data object Folders : Screen
    data object Reels : Screen
    data class Detail(val id: Long) : Screen
}

/** 画面下に出す通知。undo があれば「元に戻す」を付ける */
class UndoMessage(val text: String, val undo: (() -> Unit)?)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = (app as App).container.repository

    // ---- 画面遷移（回転しても保つため、ここに置く） ----
    val stack = mutableStateListOf<Screen>(Screen.Home)
    fun go(s: Screen) { stack.add(s) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

    // ---- 表示設定（端末に保存） ----
    private val prefs = app.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE)
    val columns = MutableStateFlow(prefs.getInt("columns", 2).coerceIn(1, 4))
    fun setColumns(n: Int) {
        columns.value = n.coerceIn(1, 4)
        prefs.edit().putInt("columns", columns.value).apply()
    }

    // ---- 一覧 ----
    val filter = MutableStateFlow<ClipFilter>(ClipFilter.All)
    val query = MutableStateFlow("")

    private fun <T> kotlinx.coroutines.flow.Flow<T>.keep(initial: T) =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val folders = repo.folders.keep(emptyList())
    val unsortedCount = repo.unsortedCount.keep(0)
    val totalCount = repo.totalCount.keep(0)
    val folderCounts = repo.folderCounts.keep(emptyMap())
    val unsorted = repo.clips(ClipFilter.Unsorted).keep(emptyList())

    val clips = combine(filter.flatMapLatest { repo.clips(it) }, query) { list, q ->
        val key = q.trim()
        if (key.isEmpty()) list
        else list.filter { c ->
            listOfNotNull(c.text, c.authorHandle, c.authorName).any { it.contains(key, ignoreCase = true) }
        }
    }.keep(emptyList())

    fun select(f: ClipFilter) {
        filter.value = f
        selected.value = emptySet()
    }

    // ---- 複数選択 ----
    val selected = MutableStateFlow<Set<Long>>(emptySet())
    fun toggle(id: Long) {
        selected.value = selected.value.let { if (id in it) it - id else it + id }
    }
    fun clearSelection() { selected.value = emptySet() }
    fun selectAll() { selected.value = clips.value.map { it.id }.toSet() }
    fun selectedClips(): List<Clip> = clips.value.filter { it.id in selected.value }

    // ---- 操作（取り消し付き） ----
    private val _events = MutableSharedFlow<UndoMessage>(extraBufferCapacity = 8)
    val events: SharedFlow<UndoMessage> = _events

    /** 整理モードで直前に使ったフォルダ */
    var lastFolderId by mutableStateOf<Long?>(null)
        private set

    fun folderName(id: Long?): String =
        if (id == null) "未整理" else folders.value.firstOrNull { it.id == id }?.name ?: "フォルダ"

    fun move(targets: List<Clip>, folderId: Long?, name: String? = null) {
        if (targets.isEmpty()) return
        repo.moveClips(targets.map { it.id }, folderId)
        if (folderId != null) lastFolderId = folderId
        val label = name ?: folderName(folderId)
        val text = if (folderId == null) "未整理に戻しました" else "「$label」に移動しました"
        _events.tryEmit(UndoMessage(text) { repo.restoreFolders(targets) })
    }

    fun createAndMove(targets: List<Clip>, name: String, emoji: String) {
        viewModelScope.launch {
            val id = repo.createFolder(name, emoji)
            move(targets, id, name.trim())
        }
    }

    fun delete(targets: List<Clip>) {
        if (targets.isEmpty()) return
        repo.deleteClips(targets.map { it.id })
        val text = if (targets.size == 1) "削除しました" else "${targets.size}件を削除しました"
        _events.tryEmit(UndoMessage(text) { repo.restoreClips(targets) })
    }

    fun refetch(targets: List<Clip>) {
        repo.refetchMany(targets.map { it.id })
        _events.tryEmit(UndoMessage(if (targets.size == 1) "再取得しています" else "${targets.size}件を再取得しています", null))
    }

    // ---- バックアップ ----
    private val backup = (app as App).container.backup

    fun exportTo(uri: android.net.Uri) {
        viewModelScope.launch {
            val msg = runCatching {
                val json = backup.export()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    getApplication<App>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
                }
                "${totalCount.value}件を書き出しました"
            }.getOrElse { "書き出せませんでした" }
            _events.tryEmit(UndoMessage(msg, null))
        }
    }

    fun importFrom(uri: android.net.Uri) {
        viewModelScope.launch {
            val msg = runCatching {
                val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    getApplication<App>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                }
                val r = backup.import(text)
                buildString {
                    append("${r.added}件を取り込みました")
                    if (r.skipped > 0) append("（保存済み${r.skipped}件はそのまま）")
                }
            }.getOrElse { e -> (e as? IllegalArgumentException)?.message ?: "読み込めませんでした" }
            _events.tryEmit(UndoMessage(msg, null))
        }
    }

    // ---- フォルダ ----
    fun addFolder(name: String, emoji: String) { repo.addFolder(name, emoji) }
    fun updateFolder(id: Long, name: String, emoji: String) { repo.updateFolder(id, name, emoji) }
    fun reorderFolders(ids: List<Long>) { repo.reorderFolders(ids) }
    fun deleteFolder(id: Long) {
        if ((filter.value as? ClipFilter.InFolder)?.id == id) filter.value = ClipFilter.All
        repo.deleteFolder(id)
    }
}
