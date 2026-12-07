package app.bukumaseiri.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.bukumaseiri.data.ClipSource
import app.bukumaseiri.data.FetchState
import app.bukumaseiri.data.ThumbKind

@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "📁",
    /** 並べ替え用 */
    val position: Int = 0,
)

@Entity(
    tableName = "clips",
    foreignKeys = [
        ForeignKey(
            entity = Folder::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["tweetId"], unique = true),
        Index(value = ["folderId", "createdAt"]),
        Index(value = ["fetchState"]),
    ],
)
data class Clip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 投稿ID。重複判定のキー */
    val tweetId: String,
    val authorHandle: String? = null,
    val authorName: String? = null,
    val text: String? = null,
    val thumbUrl: String? = null,
    val thumbKind: ThumbKind = ThumbKind.NONE,
    val mediaCount: Int = 0,
    /** サムネイルの 幅÷高さ。不明は 0 */
    val aspect: Float = 0f,
    /** null は未整理。フォルダを削除すると null に戻る */
    val folderId: Long? = null,
    val fetchState: FetchState = FetchState.PENDING,
    val fetchAttempts: Int = 0,
    val source: ClipSource = ClipSource.SHARE,
    val createdAt: Long = System.currentTimeMillis(),
)

/** フォルダごとのクリップ数（集計用） */
data class FolderCount(val folderId: Long, val n: Int)
