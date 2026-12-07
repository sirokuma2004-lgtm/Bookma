package app.bukumaseiri.data

/** 投稿情報の取得状態。 */
enum class FetchState {
    /** まだ取得していない */
    PENDING,

    /** 本文とサムネイルを取得した */
    OK,

    /** 削除済み・鍵アカウントなどで取得できない（再試行しない） */
    UNAVAILABLE,

    /** 通信の失敗や混雑。あとで再試行する */
    ERROR,
}

enum class ThumbKind { NONE, PHOTO, VIDEO, AVATAR }

enum class ClipSource { SHARE, IMPORT }
