package com.fank.wifimasterpro.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [ScanRecord::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class) // 挂载魔法转换器
abstract class AppDatabase : RoomDatabase() {

    abstract fun scanRecordDao(): ScanRecordDao

    // 经典的单例模式，确保整个 App 只有一个数据库实例，防止内存泄漏
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wifi_master_database" // 酷炫的数据库本地文件名
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}