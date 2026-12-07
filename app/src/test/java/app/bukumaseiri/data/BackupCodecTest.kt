package app.bukumaseiri.data

import app.bukumaseiri.data.backup.BackupCodec
import app.bukumaseiri.data.db.Clip
import app.bukumaseiri.data.db.Folder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {
    private val folders = listOf(Folder(id = 3, name = "レシピ", emoji = "🍳", position = 1))
    private val clips = listOf(
        Clip(
            id = 10, tweetId = "123", authorHandle = "mio", authorName = "みお", text = "本文\n2行目 \"引用\"",
            thumbUrl = "https://pbs.twimg.com/a.jpg", thumbKind = ThumbKind.VIDEO, mediaCount = 2, aspect = 0.75f,
            folderId = 3, fetchState = FetchState.OK, source = ClipSource.SHARE, createdAt = 1_700_000_000_000,
        ),
        Clip(id = 11, tweetId = "456", createdAt = 1_700_000_000_001),
    )

    @Test
    fun roundTrip_keepsEverythingButRowIds() {
        val data = BackupCodec.decode(BackupCodec.encode(folders, clips, 1L))
        assertEquals(folders, data.folders)
        assertEquals(clips.map { it.copy(id = 0) }, data.clips)
        assertNull(data.clips[1].authorHandle)
        assertNull(data.clips[1].folderId)
    }

    @Test
    fun rejectsOtherJson() {
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("""{"hello":1}""") }
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("not json") }
    }

    @Test
    fun rejectsNewerVersion() {
        val json = """{"format":"bukumaseiri-backup","version":99,"folders":[],"clips":[]}"""
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(json) }
    }

    @Test
    fun unknownEnums_fallBack() {
        val json = """{"format":"bukumaseiri-backup","version":1,"folders":[],
            "clips":[{"tweetId":"9","thumbKind":"HOLOGRAM","fetchState":"?","folderId":null}]}"""
        val c = BackupCodec.decode(json).clips.single()
        assertEquals(ThumbKind.NONE, c.thumbKind)
        assertEquals(FetchState.PENDING, c.fetchState)
    }
}
