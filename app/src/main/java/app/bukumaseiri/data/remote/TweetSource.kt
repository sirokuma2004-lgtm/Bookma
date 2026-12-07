package app.bukumaseiri.data.remote

import app.bukumaseiri.data.ThumbKind

/** 投稿情報の取得元の境界。FxTwitter が止まったら、これを実装した別の取得元に差し替える。 */
interface TweetSource {
    suspend fun fetch(tweetId: String, handleHint: String?): FetchResult
}

data class TweetMeta(
    val authorHandle: String?,
    val authorName: String?,
    val text: String,
    val thumbUrl: String?,
    val thumbKind: ThumbKind,
    val mediaCount: Int,
    val aspect: Float,
    /** 再生用の動画URL（mp4）。保存はせず、再生時に取り直す */
    val videoUrl: String? = null,
)

sealed interface FetchResult {
    data class Found(val tweet: TweetMeta) : FetchResult

    /** 削除済み・鍵アカウントなど。再試行しない */
    data object NotFound : FetchResult

    /** 通信の失敗や混雑。あとで再試行する */
    data class Failed(val retryAfterMs: Long? = null) : FetchResult
}
