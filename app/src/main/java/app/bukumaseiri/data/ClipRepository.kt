package app.bukumaseiri.data

import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.data.db.ClipDao
import app.bukumaseiri.data.db.Folder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

sealed interface ClipFilter {
    data object All : ClipFilter
    data object Unsorted : ClipFilter
    data class InFolder(val id: Long) : ClipFilter
}

sealed interface SaveResult {
    /** 保存した（または保存済みだった）。フォルダ選択に進む */
    data class Saved(val id: Long, val alreadySaved: Boolean) : SaveResult

    /** X の投稿のURLが見つからない */
    data object NotXPost : SaveResult
}

class ClipRepository(
    private val dao: ClipDao,
    private val fetcher: ClipFetcher,
    private val scope: CoroutineScope,
    private val source: app.bukumaseiri.data.remote.TweetSource,
) {
    val folders: Flow<List<Folder>> = dao.folders()
    val unsortedCount: Flow<Int> = dao.unsortedCount()
    val totalCount: Flow<Int> = dao.totalCount()
    val folderCounts: Flow<Map<Long, Int>> = dao.folderCounts().map { list -> list.associate { it.folderId to it.n } }
    val topFolderIds: Flow<List<Long>> = dao.topFolderIds()

    fun clips(filter: ClipFilter): Flow<List<Clip>> = when (filter) {
        ClipFilter.All -> dao.all()
        ClipFilter.Unsorted -> dao.unsorted()
        is ClipFilter.InFolder -> dao.inFolder(filter.id)
    }

    fun observe(id: Long): Flow<Clip?> = dao.observe(id)

    /**
     * 共有されたテキストから X の投稿を取り出して保存する。
     * 保存は通信を待たずに終わらせ、サムネイルと本文の取得は裏で続ける。
     */
    suspend fun saveFromShare(text: String): SaveResult {
        val ref = TweetIds.extract(text) ?: return SaveResult.NotXPost

        dao.findByTweetId(ref.tweetId)?.let { existing ->
            // 前回の取得が終わっていなければ、もう一度試す
            if (existing.fetchState == FetchState.PENDING || existing.fetchState == FetchState.ERROR) {
                scope.launch { fetcher.fetchAndStore(existing.id) }
            }
            return SaveResult.Saved(existing.id, alreadySaved = true)
        }

        val id = dao.insert(Clip(tweetId = ref.tweetId, authorHandle = ref.handle, source = ClipSource.SHARE))
        if (id <= 0) {
            // ほぼ同時に保存された場合
            val existing = dao.findByTweetId(ref.tweetId) ?: return SaveResult.NotXPost
            return SaveResult.Saved(existing.id, alreadySaved = true)
        }
        scope.launch { fetcher.fetchAndStore(id) }
        return SaveResult.Saved(id, alreadySaved = false)
    }

    suspend fun createFolder(name: String, emoji: String): Long =
        dao.insertFolder(
            Folder(
                name = name.trim(),
                emoji = emoji.ifBlank { "📁" },
                position = dao.nextFolderPosition(),
            ),
        )

    fun addFolder(name: String, emoji: String): Job = scope.launch { createFolder(name, emoji) }

    fun deleteFolder(id: Long): Job = scope.launch { dao.deleteFolder(id) }

    fun moveClip(id: Long, folderId: Long?): Job = scope.launch { dao.move(id, folderId) }

    fun deleteClip(id: Long): Job = scope.launch { dao.delete(id) }

    fun moveClips(ids: List<Long>, folderId: Long?): Job = scope.launch { dao.moveMany(ids, folderId) }

    fun deleteClips(ids: List<Long>): Job = scope.launch { dao.deleteMany(ids) }

    /** 取り消し：削除したクリップを元に戻す */
    fun restoreClips(clips: List<Clip>): Job = scope.launch { dao.insertAll(clips) }

    /** 取り消し：移動前のフォルダに戻す */
    fun restoreFolders(clips: List<Clip>): Job = scope.launch {
        clips.groupBy { it.folderId }.forEach { (folderId, list) -> dao.moveMany(list.map { it.id }, folderId) }
    }

    fun updateFolder(id: Long, name: String, emoji: String): Job =
        scope.launch { dao.updateFolder(id, name.trim(), emoji.ifBlank { "📁" }) }

    fun reorderFolders(ids: List<Long>): Job = scope.launch {
        ids.forEachIndexed { i, id -> dao.setFolderPosition(id, i) }
    }

    fun refetchMany(ids: List<Long>): Job = scope.launch { ids.forEach { fetcher.fetchAndStore(it) } }

    /** 再生用の動画URLを取得元に問い合わせる。取れなければ null */
    suspend fun videoUrl(clip: Clip): String? =
        (source.fetch(clip.tweetId, clip.authorHandle) as? app.bukumaseiri.data.remote.FetchResult.Found)?.tweet?.videoUrl

    /** サムネイルと本文を取り直す。 */
    fun refetch(id: Long): Job = scope.launch { fetcher.fetchAndStore(id) }
}
