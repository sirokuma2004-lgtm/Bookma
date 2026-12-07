package app.bukumaseiri.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * バージョンを上げるときは、必ず Migration を書き、そのテストも用意する
 * （保存済みのデータを消さない。要件の「互換性」）。
 */
@Database(entities = [Folder::class, Clip::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): ClipDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "bukumaseiri.db").build()
    }
}
