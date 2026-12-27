package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.AlbumDao
import com.example.data.dao.BrowserBookmarkDao
import com.example.data.dao.DirectoryDao
import com.example.data.dao.ErrorLogDao
import com.example.data.dao.FarGalleryDao
import com.example.data.dao.IntruderEventDao
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaBookmarkDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.PersonalRecordDao
import com.example.data.dao.PlaybackMemoryDao
import com.example.data.dao.SavedFilterViewDao
import com.example.data.dao.SecretWalletDao
import com.example.data.dao.SecurityAuditDao
import com.example.data.dao.SourceDao
import com.example.data.dao.TransferHistoryDao
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.ErrorLogEntity
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.IntruderEventEntity
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.OperationJournalEntity
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.SourceEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaFts
import com.example.data.model.VaultMediaItem

@Database(
    entities = [
        VaultMediaItem::class,
        VaultMediaFts::class,
        IntruderEventEntity::class,
        OperationJournalEntity::class,
        SourceEntity::class,
        PlaybackMemoryEntity::class,
        VaultAlbumEntity::class,
        SecretWalletEntry::class,
        SavedFilterViewEntity::class,
        BrowserBookmarkEntity::class,
        SecurityAuditEventEntity::class,
        MediaBookmarkEntity::class,
        VaultDirectoryEntity::class,
        VaultMediaAlbumCrossRef::class,
        FarGalleryConnectionEntity::class,
        FarGallerySyncItemEntity::class,
        TransferHistoryEntity::class,
        ErrorLogEntity::class,
        PersonalRecordEntity::class
    ],
    version = 21,
    exportSchema = true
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
    abstract fun browserBookmarkDao(): BrowserBookmarkDao
    abstract fun securityAuditDao(): SecurityAuditDao
    abstract fun mediaBookmarkDao(): MediaBookmarkDao
    abstract fun directoryDao(): DirectoryDao
    abstract fun mediaAlbumRefDao(): MediaAlbumRefDao
    abstract fun farGalleryDao(): FarGalleryDao
    abstract fun transferHistoryDao(): TransferHistoryDao
    abstract fun errorLogDao(): ErrorLogDao
    abstract fun personalRecordDao(): PersonalRecordDao

    companion object {
        @Volatile
        private var INSTANCE: VaultDatabase? = null

        val MIGRATION_9_10 = VaultDatabaseMigrations.MIGRATION_9_10
        val MIGRATION_10_11 = VaultDatabaseMigrations.MIGRATION_10_11
        val MIGRATION_11_12 = VaultDatabaseMigrations.MIGRATION_11_12
        val MIGRATION_12_13 = VaultDatabaseMigrations.MIGRATION_12_13
        val MIGRATION_13_14 = VaultDatabaseMigrations.MIGRATION_13_14
        val MIGRATION_14_15 = VaultDatabaseMigrations.MIGRATION_14_15
        val MIGRATION_15_16 = VaultDatabaseMigrations.MIGRATION_15_16
        val MIGRATION_16_17 = VaultDatabaseMajorMigrations.MIGRATION_16_17
        val MIGRATION_17_18 = VaultDatabaseMigrations.MIGRATION_17_18
        val MIGRATION_18_19 = VaultDatabaseMigrations.MIGRATION_18_19
        val MIGRATION_19_20 = VaultDatabaseMajorMigrations.MIGRATION_19_20
        val MIGRATION_20_21 = VaultDatabaseMajorMigrations.MIGRATION_20_21

        fun getInstance(context: Context): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "sim_vault_database.db"
                )
                    .addMigrations(
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21
                    )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun resetInstance() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }
    }
}
