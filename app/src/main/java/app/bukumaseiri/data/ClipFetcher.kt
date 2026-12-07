package app.bukumaseiri.data

import app.bukumaseiri.data.db.ClipDao
import app.bukumaseiri.data.remote.FetchResult
import app.bukumaseiri.data.remote.TweetSource

/** 1件のクリップの投稿情報を取得して保存する。共有直後の取得と、段階4の取得キューが同じ処理を使う。 */
class ClipFetcher(
    private val dao: ClipDao,
    private val source: TweetSource,
) {
    /** 取得に成功したら true。 */
    suspend fun fetchAndStore(clipId: Long): Boolean {
        val clip = dao.get(clipId) ?: return false
        return when (val result = source.fetch(clip.tweetId, clip.authorHandle)) {
            is FetchResult.Found -> {
                val t = result.tweet
                dao.applyMeta(
                    id = clipId,
                    handle = t.authorHandle,
                    name = t.authorName,
                    text = t.text,
                    thumbUrl = t.thumbUrl,
                    thumbKind = t.thumbKind,
                    mediaCount = t.mediaCount,
                    aspect = t.aspect,
                    state = FetchState.OK,
                )
                true
            }
            FetchResult.NotFound -> {
                dao.recordAttempt(clipId, FetchState.UNAVAILABLE)
                false
            }
            is FetchResult.Failed -> {
                dao.recordAttempt(clipId, FetchState.ERROR)
                false
            }
        }
    }
}
