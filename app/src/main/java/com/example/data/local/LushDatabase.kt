package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        InstalledVersionEntity::class,
        InstalledContentEntity::class,
        ServerEntity::class,
        DownloadHistoryEntity::class,
        ControlLayoutEntity::class,
        FavoriteProjectEntity::class,
        SkinHistoryEntity::class,
        CapeHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LushDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun installedVersionDao(): InstalledVersionDao
    abstract fun installedContentDao(): InstalledContentDao
    abstract fun serverDao(): ServerDao
    abstract fun downloadHistoryDao(): DownloadHistoryDao
    abstract fun controlLayoutDao(): ControlLayoutDao
    abstract fun favoriteProjectDao(): FavoriteProjectDao
    abstract fun skinHistoryDao(): SkinHistoryDao
    abstract fun capeHistoryDao(): CapeHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: LushDatabase? = null

        fun getInstance(context: Context): LushDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LushDatabase::class.java,
                    "lush_launcher.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
