package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AlbumDao
import com.example.data.dao.IntruderEventDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.PlaybackMemoryDao
import com.example.data.dao.SavedFilterViewDao
import com.example.data.dao.SecretWalletDao
import com.example.data.dao.SourceDao
import com.example.data.model.IntruderEventEntity
import com.example.data.model.OperationJournalEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SourceEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem

@Database(
    entities = [
        VaultMediaItem::class,
        IntruderEventEntity::class,
        OperationJournalEntity::class,
        SourceEntity::class,
        PlaybackMemoryEntity::class,
        VaultAlbumEntity::class,
        SecretWalletEntry::class,
        SavedFilterViewEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun mediaDao(): MediaDao
    abstract fun intruderEventDao(): IntruderEventDao
    abstract fun operationJournalDao(): OperationJournalDao
    abstract fun sourceDao(): SourceDao
    abstract fun playbackMemoryDao(): PlaybackMemoryDao
    abstract fun albumDao(): AlbumDao
    abstract fun secretWalletDao(): SecretWalletDao
    abstract fun savedFilterViewDao(): SavedFilterViewDao

    companion object {
        @Volatile
        private var INSTANCE: VaultDatabase? = null

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vault_media ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vault_albums (
                        folderName TEXT NOT NULL PRIMARY KEY,
                        iconKey TEXT NOT NULL DEFAULT 'folder',
                        accentHex INTEGER NOT NULL DEFAULT 4279286145,
                        isPinned INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS secret_wallet (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'LOGIN',
                        usernameOrHint TEXT NOT NULL DEFAULT '',
                        encryptedPayload TEXT NOT NULL DEFAULT '',
                        isFavorite INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_filter_views (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        tabScope TEXT NOT NULL DEFAULT 'ALL',
                        sourceId TEXT,
                        folderName TEXT,
                        tagFilter TEXT NOT NULL DEFAULT 'ALL',
                        favoritesOnly INTEGER NOT NULL DEFAULT 0,
                        sortOption TEXT NOT NULL DEFAULT 'DATE_DESC',
                        durationBucket TEXT NOT NULL DEFAULT 'ALL',
                        gridColumns INTEGER NOT NULL DEFAULT 3,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "sim_vault_database.db"
                )
                    .addMigrations(MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
