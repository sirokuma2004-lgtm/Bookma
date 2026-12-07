package app.bukumaseiri.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TweetIdsTest {
    @Test
    fun extract_fromShareText_withTrackingQuery() {
        val ref = TweetIds.extract("おもしろい https://x.com/someone/status/1234567890123456789?s=20&t=abc")
        assertEquals(TweetIds.Ref("1234567890123456789", "someone"), ref)
    }

    @Test
    fun extract_twitterDotCom() {
        val ref = TweetIds.extract("https://twitter.com/Foo_Bar/status/42")
        assertEquals(TweetIds.Ref("42", "Foo_Bar"), ref)
    }

    @Test
    fun extract_iStatus_hasNoHandle() {
        assertEquals(TweetIds.Ref("555", null), TweetIds.extract("https://x.com/i/status/555"))
        assertEquals(TweetIds.Ref("556", null), TweetIds.extract("https://twitter.com/i/web/status/556"))
    }

    @Test
    fun extract_skipsNonXUrl_andFindsLaterXUrl() {
        val ref = TweetIds.extract("https://example.com/a https://x.com/u/status/9")
        assertEquals(TweetIds.Ref("9", "u"), ref)
    }

    @Test
    fun extract_returnsNull_forNonXUrl() {
        assertNull(TweetIds.extract("https://example.com/status/123"))
        assertNull(TweetIds.extract("URLなしの文章"))
    }

    @Test
    fun extract_returnsNull_forProfileUrl() {
        assertNull(TweetIds.extract("https://x.com/someone"))
    }

    @Test
    fun extract_ignoresTrailingPunctuation() {
        val ref = TweetIds.extract("見て（https://x.com/u/status/77）")
        assertEquals(TweetIds.Ref("77", "u"), ref)
    }

    @Test
    fun urlOf_buildsCanonicalUrl() {
        assertEquals("https://x.com/u/status/1", TweetIds.urlOf("1", "u"))
        assertEquals("https://x.com/i/status/1", TweetIds.urlOf("1", null))
        assertEquals("https://x.com/i/status/1", TweetIds.urlOf("1", ""))
    }
}
