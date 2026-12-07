package app.bukumaseiri.data

import app.bukumaseiri.data.remote.FxTwitterParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FxTwitterParserTest {
    private fun tweetJson(media: String = "", extra: String = "") = """
        {"code":200,"message":"OK","tweet":{
          "text":"  本文です  ",
          "author":{"name":"表示名","screen_name":"someone","avatar_url":"https://pbs.twimg.com/profile_images/a.jpg"}
          $media $extra
        }}
    """.trimIndent()

    @Test
    fun photo_isPreferred_withAspect() {
        val json = tweetJson(
            media = ""","media":{"photos":[{"url":"https://pbs.twimg.com/media/p1.jpg","width":1200,"height":800},{"url":"https://pbs.twimg.com/media/p2.jpg","width":100,"height":100}]}""",
        )
        val meta = FxTwitterParser.parse(json, null)
        assertNotNull(meta)
        meta!!
        assertEquals(ThumbKind.PHOTO, meta.thumbKind)
        assertEquals("https://pbs.twimg.com/media/p1.jpg", meta.thumbUrl)
        assertEquals(2, meta.mediaCount)
        assertEquals(1.5f, meta.aspect, 0.001f)
        assertEquals("someone", meta.authorHandle)
        assertEquals("表示名", meta.authorName)
        assertEquals("本文です", meta.text)
    }

    @Test
    fun video_usesThumbnail() {
        val json = tweetJson(
            media = ""","media":{"videos":[{"thumbnail_url":"https://pbs.twimg.com/v.jpg","url":"https://video.twimg.com/v.mp4","width":1280,"height":720}]}""",
        )
        val meta = FxTwitterParser.parse(json, null)!!
        assertEquals(ThumbKind.VIDEO, meta.thumbKind)
        assertEquals("https://pbs.twimg.com/v.jpg", meta.thumbUrl)
        assertEquals("https://video.twimg.com/v.mp4", meta.videoUrl)
        assertEquals(1, meta.mediaCount)
    }

    @Test
    fun quoteMedia_isUsed_whenOwnMediaIsMissing() {
        val json = tweetJson(
            extra = ""","quote":{"media":{"photos":[{"url":"https://pbs.twimg.com/media/q.jpg","width":600,"height":600}]}}""",
        )
        val meta = FxTwitterParser.parse(json, null)!!
        assertEquals(ThumbKind.PHOTO, meta.thumbKind)
        assertEquals("https://pbs.twimg.com/media/q.jpg", meta.thumbUrl)
        // 自分の投稿のメディアではないので、枚数には数えない
        assertEquals(0, meta.mediaCount)
    }

    @Test
    fun noMedia_fallsBackToAvatar() {
        val meta = FxTwitterParser.parse(tweetJson(), null)!!
        assertEquals(ThumbKind.AVATAR, meta.thumbKind)
        assertEquals("https://pbs.twimg.com/profile_images/a.jpg", meta.thumbUrl)
        assertEquals(1f, meta.aspect, 0.001f)
    }

    @Test
    fun noMediaAndNoAvatar_isNone() {
        val json = """{"code":200,"tweet":{"text":"x","author":{"screen_name":"u"}}}"""
        val meta = FxTwitterParser.parse(json, null)!!
        assertEquals(ThumbKind.NONE, meta.thumbKind)
        assertNull(meta.thumbUrl)
        assertEquals(0f, meta.aspect, 0.001f)
    }

    @Test
    fun handle_fallsBackToHint() {
        val json = """{"code":200,"tweet":{"text":"x","author":{"name":"n"}}}"""
        assertEquals("hinted", FxTwitterParser.parse(json, "hinted")!!.authorHandle)
    }

    @Test
    fun missingTweet_returnsNull() {
        assertNull(FxTwitterParser.parse("""{"code":404,"message":"NOT_FOUND"}""", null))
    }
}
