package app.bukumaseiri.data.backup

import app.bukumaseiri.data.ClipSource
import app.bukumaseiri.data.FetchState
import app.bukumaseiri.data.ThumbKind
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.data.db.Folder
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class BackupData(val folders: List<Folder>, val clips: List<Clip>)

/**
 * バックアップファイル（JSON）の読み書き。端末なしでテストできるよう、保存処理から切り離してある。
 * 形式を変えるときは VERSION を上げ、古い版も読めるようにしておくこと。
 */
object BackupCodec {
    const val FORMAT = "bukumaseiri-backup"
    const val VERSION = 1

    fun encode(folders: List<Folder>, clips: List<Clip>, exportedAt: Long): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAt", exportedAt)
            .put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().put("id", f.id).put("name", f.name).put("emoji", f.emoji).put("position", f.position))
                }
            })
            .put("clips", JSONArray().apply {
                clips.forEach { c ->
                    put(
                        JSONObject()
                            .put("tweetId", c.tweetId)
                            .put("authorHandle", c.authorHandle ?: JSONObject.NULL)
                            .put("authorName", c.authorName ?: JSONObject.NULL)
                            .put("text", c.text ?: JSONObject.NULL)
                            .put("thumbUrl", c.thumbUrl ?: JSONObject.NULL)
                            .put("thumbKind", c.thumbKind.name)
                            .put("mediaCount", c.mediaCount)
                            .put("aspect", c.aspect.toDouble())
                            .put("folderId", c.folderId ?: JSONObject.NULL)
                            .put("fetchState", c.fetchState.name)
                            .put("source", c.source.name)
                            .put("createdAt", c.createdAt),
                    )
                }
            })
        return root.toString()
    }

    /** 読めない・形式が違うときは IllegalArgumentException */
    fun decode(text: String): BackupData {
        val root = try { JSONObject(text) } catch (e: JSONException) { throw IllegalArgumentException("JSONとして読めません", e) }
        require(root.optString("format") == FORMAT) { "ブクマ整理のバックアップではありません" }
        require(root.optInt("version", 0) in 1..VERSION) { "新しい版のアプリで作られたバックアップです" }

        val folders = root.optJSONArray("folders").objects().map { o ->
            Folder(
                id = o.getLong("id"),
                name = o.getString("name"),
                emoji = o.optString("emoji").ifBlank { "📁" },
                position = o.optInt("position"),
            )
        }
        val clips = root.optJSONArray("clips").objects().mapNotNull { o ->
            val tweetId = o.optString("tweetId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Clip(
                tweetId = tweetId,
                authorHandle = o.str("authorHandle"),
                authorName = o.str("authorName"),
                text = o.str("text"),
                thumbUrl = o.str("thumbUrl"),
                thumbKind = enumOr(o.optString("thumbKind"), ThumbKind.NONE),
                mediaCount = o.optInt("mediaCount"),
                aspect = o.optDouble("aspect", 0.0).toFloat(),
                folderId = if (o.isNull("folderId")) null else o.optLong("folderId"),
                fetchState = enumOr(o.optString("fetchState"), FetchState.PENDING),
                source = enumOr(o.optString("source"), ClipSource.IMPORT),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
        return BackupData(folders, clips)
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONObject.str(key: String): String? = if (isNull(key)) null else optString(key)

    private inline fun <reified E : Enum<E>> enumOr(name: String, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: fallback
}
