package com.linxi.mandu.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SourceEntity::class,
        BookEntity::class,
        PageEntity::class,
        BookmarkEntity::class,
        ArchiveSecretEntity::class,
        ScanIgnoreEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun bookDao(): BookDao
    abstract fun pageDao(): PageDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun archiveSecretDao(): ArchiveSecretDao
    abstract fun scanIgnoreDao(): ScanIgnoreDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "mandu.db",
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
