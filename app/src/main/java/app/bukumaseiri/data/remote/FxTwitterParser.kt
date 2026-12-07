package app.bukumaseiri.data.remote

import app.bukumaseiri.data.ThumbKind
import org.json.JSONObject

/** FxTwitter の応答（JSON）を読む。通信から切り離してあるので、端末なしでテストできる。 */
object FxTwitterParser {
    private data class Pick(val url: String, val w: Int, val h: Int, val video: Boolean, val videoUrl: String? = null)

    /** 投稿として読めなければ null。 */
    fun parse(body: String, handleHint: String?): TweetMeta? {
        val tweet = JSONObject(body).optJSONObject("tweet") ?: return null
        val author = tweet.optJSONObject("author")
        val media = tweet.optJSONObject("media")

        val pick = pickMedia(media) ?: pickMedia(tweet.optJSONObject("quote")?.optJSONObject("media"))
        val avatar = author?.optString("avatar_url")?.takeIf { it.isNotBlank() }

        val handle = author?.optString("screen_name").orEmpty().ifBlank { handleHint.orEmpty() }.ifBlank { null }
        val name = author?.optString("name")?.takeIf { it.isNotBlank() }

        val kind = when {
            pick == null && avatar != null -> ThumbKind.AVATAR
            pick == null -> ThumbKind.NONE
            pick.video -> ThumbKind.VIDEO
            else -> ThumbKind.PHOTO
        }
        val aspect = when {
            pick != null && pick.w > 0 && pick.h > 0 -> pick.w.toFloat() / pick.h
            kind == ThumbKind.AVATAR -> 1f
            else -> 0f
        }
        val count = (media?.optJSONArray("photos")?.length() ?: 0) + (media?.optJSONArray("videos")?.length() ?: 0)

        return TweetMeta(
            authorHandle = handle,
            authorName = name,
            text = tweet.optString("text").trim(),
            thumbUrl = pick?.url ?: avatar,
            thumbKind = kind,
            mediaCount = count,
            aspect = aspect,
            videoUrl = pick?.videoUrl,
        )
    }

    /** 写真 → 動画のサムネイルの順で、最初に見つかったメディアを返す。 */
    private fun pickMedia(media: JSONObject?): Pick? {
        media ?: return null
        media.optJSONArray("photos")?.optJSONObject(0)?.let { p ->
            val url = p.optString("url")
            if (url.isNotBlank()) return Pick(url, p.optInt("width"), p.optInt("height"), video = false)
        }
        media.optJSONArray("videos")?.optJSONObject(0)?.let { v ->
            val url = v.optString("thumbnail_url")
            if (url.isNotBlank()) {
                return Pick(
                    url, v.optInt("width"), v.optInt("height"), video = true,
                    videoUrl = v.optString("url").takeIf { it.isNotBlank() },
                )
            }
        }
        return null
    }
}
