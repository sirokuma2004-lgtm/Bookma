package app.bukumaseiri.ui.share

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.bukumaseiri.ui.theme.AppTheme
import app.bukumaseiri.App

/** 共有シートから呼ばれ、投稿を保存したうえで、保存先フォルダの選択シートを出す。 */
class ShareReceiverActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val repo = (application as App).container.repository
        setContent {
            AppTheme {
                ShareSheet(repo = repo, text = text, onDone = { finish() })
            }
        }
    }
}
