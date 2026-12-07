package app.bukumaseiri.data.remote

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException

/** 非公式の FxTwitter API から投稿情報を取得する。 */
class FxTwitterSource(
    private val baseUrl: String = "https://api.fxtwitter.com",
) : TweetSource {

    override suspend fun fetch(tweetId: String, handleHint: String?): FetchResult = withContext(Dispatchers.IO) {
        try {
            // 投稿者が分からないとき（IDだけの取り込み）は "i" を入れる。受け付けられるかは実機で要確認。
            val handle = handleHint ?: "i"
            val conn = (URL("$baseUrl/$handle/status/$tweetId").openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                when (conn.responseCode) {
                    200 -> {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        FxTwitterParser.parse(body, handleHint)
                            ?.let { FetchResult.Found(it) }
                            ?: FetchResult.Failed()
                    }
                    401, 403, 404, 410 -> FetchResult.NotFound
                    429 -> FetchResult.Failed(
                        retryAfterMs = conn.getHeaderField("Retry-After")?.toLongOrNull()?.times(1000),
                    )
                    else -> FetchResult.Failed()
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: IOException) {
            FetchResult.Failed()
        } catch (e: JSONException) {
            FetchResult.Failed()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 8_000
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
    }
}
