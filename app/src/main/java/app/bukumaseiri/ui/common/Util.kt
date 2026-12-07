package app.bukumaseiri.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import app.bukumaseiri.data.TweetIds
import app.bukumaseiri.data.db.Clip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun openInX(context: Context, clip: Clip) {
    val url = TweetIds.urlOf(clip.tweetId, clip.authorHandle)
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun savedDate(millis: Long): String = SimpleDateFormat("yyyy年M月d日", Locale.JAPAN).format(Date(millis))

fun Clip.handleLabel(): String? = authorHandle?.let { "@$it" }
