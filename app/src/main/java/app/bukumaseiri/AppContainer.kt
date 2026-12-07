package app.bukumaseiri

import android.content.Context
import app.bukumaseiri.data.ClipFetcher
import app.bukumaseiri.data.ClipRepository
import app.bukumaseiri.data.backup.BackupManager
import app.bukumaseiri.data.db.AppDatabase
import app.bukumaseiri.data.remote.FxTwitterSource
import app.bukumaseiri.data.remote.TweetSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** 手動のDI。小さなアプリなので、フレームワークは使わない。 */
class AppContainer(context: Context) {
    private val database = AppDatabase.create(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** 取得元はここで差し替える（FxTwitter が止まったとき） */
    val tweetSource: TweetSource = FxTwitterSource()

    private val fetcher = ClipFetcher(database.dao(), tweetSource)
    val repository = ClipRepository(database.dao(), fetcher, scope, tweetSource)
    val backup = BackupManager(database)
}
