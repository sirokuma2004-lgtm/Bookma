package app.bukumaseiri.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.bukumaseiri.data.FetchState
import app.bukumaseiri.data.ThumbKind
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipDao {
    // ---- 一覧（段階3でページングに置き換える） ----
    @Query("SELECT * FROM clips ORDER BY createdAt DESC")
    fun all(): Flow<List<Clip>>

    @Query("SELECT * FROM clips WHERE folderId IS NULL ORDER BY createdAt DESC")
    fun unsorted(): Flow<List<Clip>>

    @Query("SELECT * FROM clips WHERE folderId = :folderId ORDER BY createdAt DESC")
    fun inFolder(folderId: Long): Flow<List<Clip>>

    @Query("SELECT COUNT(*) FROM clips WHERE folderId IS NULL")
    fun unsortedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM clips")
    fun totalCount(): Flow<Int>

    @Query("SELECT folderId, COUNT(*) AS n FROM clips WHERE folderId IS NOT NULL GROUP BY folderId")
    fun folderCounts(): Flow<List<FolderCount>>

    /** よく使う（中身の多い）フォルダ */
    @Query("SELECT folderId FROM clips WHERE folderId IS NOT NULL GROUP BY folderId ORDER BY COUNT(*) DESC LIMIT 3")
    fun topFolderIds(): Flow<List<Long>>

    // ---- バックアップ ----
    @Query("SELECT * FROM clips ORDER BY createdAt")
    suspend fun clipsOnce(): List<Clip>

    @Query("SELECT * FROM folders ORDER BY position, id")
    suspend fun foldersOnce(): List<Folder>

    @Query("SELECT * FROM folders WHERE name = :name LIMIT 1")
    suspend fun findFolderByName(name: String): Folder?

    // ---- 1件 ----
    @Query("SELECT * FROM clips WHERE id = :id")
    fun observe(id: Long): Flow<Clip?>

    @Query("SELECT * FROM clips WHERE id = :id")
    suspend fun get(id: Long): Clip?

    @Query("SELECT * FROM clips WHERE tweetId = :tweetId LIMIT 1")
    suspend fun findByTweetId(tweetId: String): Clip?

    /** 重複（tweetId が同じ）のときは何もせず -1 を返す */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(clip: Clip): Long

    @Query(
        "UPDATE clips SET authorHandle = COALESCE(:handle, authorHandle), authorName = :name, text = :text, " +
            "thumbUrl = :thumbUrl, thumbKind = :thumbKind, mediaCount = :mediaCount, aspect = :aspect, " +
            "fetchState = :state, fetchAttempts = fetchAttempts + 1 WHERE id = :id"
    )
    suspend fun applyMeta(
        id: Long,
        handle: String?,
        name: String?,
        text: String?,
        thumbUrl: String?,
        thumbKind: ThumbKind,
        mediaCount: Int,
        aspect: Float,
        state: FetchState,
    )

    @Query("UPDATE clips SET fetchState = :state, fetchAttempts = fetchAttempts + 1 WHERE id = :id")
    suspend fun recordAttempt(id: Long, state: FetchState)

    @Query("UPDATE clips SET folderId = :folderId WHERE id = :id")
    suspend fun move(id: Long, folderId: Long?)

    @Query("DELETE FROM clips WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE clips SET folderId = :folderId WHERE id IN (:ids)")
    suspend fun moveMany(ids: List<Long>, folderId: Long?)

    @Query("DELETE FROM clips WHERE id IN (:ids)")
    suspend fun deleteMany(ids: List<Long>)

    /** 削除の取り消し用。元のIDのまま戻す */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(clips: List<Clip>)

    // ---- フォルダ ----
    @Query("SELECT * FROM folders ORDER BY position, id")
    fun folders(): Flow<List<Folder>>

    @Insert
    suspend fun insertFolder(folder: Folder): Long

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM folders")
    suspend fun nextFolderPosition(): Int

    @Query("UPDATE folders SET name = :name, emoji = :emoji WHERE id = :id")
    suspend fun updateFolder(id: Long, name: String, emoji: String)

    @Query("UPDATE folders SET position = :position WHERE id = :id")
    suspend fun setFolderPosition(id: Long, position: Int)

    /** 中のクリップは、外部キーの SET NULL で未整理に戻る */
    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolder(id: Long)
}
