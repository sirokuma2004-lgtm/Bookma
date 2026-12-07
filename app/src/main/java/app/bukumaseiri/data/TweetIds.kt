package app.bukumaseiri.data

import java.net.URI

/** X の投稿URL・ID の取り扱い。重複判定は URL ではなく投稿ID で行う。 */
object TweetIds {
    data class Ref(val tweetId: String, val handle: String?)

    private val urlRegex = Regex("https?://\\S+")
    private val hosts = setOf(
        "x.com", "www.x.com", "mobile.x.com",
        "twitter.com", "www.twitter.com", "mobile.twitter.com",
        "fxtwitter.com", "vxtwitter.com", "fixupx.com",
    )

    // /user/status/123、/i/status/123、/i/web/status/123 に対応する
    private val pathRegex = Regex("^/(?:i/(?:web/)?status(?:es)?|([A-Za-z0-9_]+)/status(?:es)?)/(\\d+)")

    /** 共有されたテキストから、最初に見つかった X の投稿を取り出す。 */
    fun extract(text: String): Ref? {
        for (m in urlRegex.findAll(text)) {
            parseUrl(m.value)?.let { return it }
        }
        return null
    }

    fun parseUrl(raw: String): Ref? {
        val cleaned = raw.trimEnd('.', ',', ')', ']', '」', '』', '、', '。')
        val uri = runCatching { URI(cleaned) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in hosts) return null
        val m = pathRegex.find(uri.path ?: return null) ?: return null
        val handle = m.groupValues[1].ifEmpty { null }
        return Ref(tweetId = m.groupValues[2], handle = handle)
    }

    /** 投稿IDからURLを組み立てる。投稿者が不明なときは /i/status/ 形式にする。 */
    fun urlOf(tweetId: String, handle: String?): String =
        if (handle.isNullOrBlank()) "https://x.com/i/status/$tweetId"
        else "https://x.com/$handle/status/$tweetId"
}
