package app.bukumaseiri.data.backup

import androidx.room.withTransaction
import app.bukumaseiri.data.db.AppDatabase
import app.bukumaseiri.data.db.Folder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportResult(val added: Int, val skipped: Int, val foldersCreated: Int)

/** 全データの書き出しと、バックアップからの取り込み（今のデータは消さずに足す）。 */
class BackupManager(private val db: AppDatabase) {

    suspend fun export(): String = withContext(Dispatchers.IO) {
        val dao = db.dao()
        BackupCodec.encode(dao.foldersOnce(), dao.clipsOnce(), System.currentTimeMillis())
    }

    /**
     * フォルダは名前で突き合わせ、無ければ作る。クリップは投稿IDで突き合わせ、保存済みのものはそのままにする。
     */
    suspend fun import(text: String): ImportResult = withContext(Dispatchers.IO) {
        val data = BackupCodec.decode(text)
        val dao = db.dao()
        db.withTransaction {
            var created = 0
            val idMap = HashMap<Long, Long>()
            data.folders.sortedBy { it.position }.forEach { f ->
                val existing = dao.findFolderByName(f.name)
                idMap[f.id] = existing?.id ?: run {
                    created++
                    dao.insertFolder(Folder(name = f.name, emoji = f.emoji, position = dao.nextFolderPosition()))
                }
            }
            var added = 0
            var skipped = 0
            data.clips.forEach { c ->
                if (dao.findByTweetId(c.tweetId) != null) {
                    skipped++
                } else {
                    dao.insert(c.copy(id = 0, folderId = c.folderId?.let { idMap[it] }))
                    added++
                }
            }
            ImportResult(added, skipped, created)
        }
    }
}
