package edu.wsu.skillswap.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.concurrent.Executors

@Database(
    entities = [StudentRow::class, SkillRow::class, SkillPostRow::class, DaySlotRow::class],
    version = 1,
    exportSchema = false
)
abstract class SkillSwapDb : RoomDatabase() {

    abstract fun swapDao(): SwapDao

    companion object {
        const val SQL_LOG_TAG = "SkillSwapSQL"

        @Volatile
        private var cachedDb: SkillSwapDb? = null

        fun get(context: Context): SkillSwapDb =
            cachedDb ?: synchronized(this) {
                cachedDb ?: buildDb(context.applicationContext).also { cachedDb = it }
            }

        private fun buildDb(appContext: Context): SkillSwapDb =
            Room.databaseBuilder(appContext, SkillSwapDb::class.java, "skillswap.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        SeedData.loadCheckin2Rows(db)
                    }
                })
                // Prints every statement Room sends to SQLite into Logcat (filter: SkillSwapSQL).
                // This is how I see what the ORM is really doing underneath.
                .setQueryCallback(
                    { sql, args -> Log.d(SQL_LOG_TAG, "$sql  args=$args") },
                    Executors.newSingleThreadExecutor()
                )
                .build()
    }
}
