package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 ORDER BY dateAdded DESC")
    fun getAllMedia(): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE mediaType = :type AND isTrash = 0 ORDER BY dateAdded DESC")
    fun getMediaByType(type: String): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE isFavorite = 1 AND isTrash = 0 ORDER BY dateAdded DESC")
    fun getFavoriteMedia(): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: Long): VaultMediaItem?

    @Query("SELECT * FROM vault_media WHERE uriString = :uriString LIMIT 1")
    suspend fun getMediaByUri(uriString: String): VaultMediaItem?

    @Query("SELECT * FROM vault_media WHERE fileName LIKE '%' || :query || '%' AND isTrash = 0 ORDER BY dateAdded DESC")
    fun searchMedia(query: String): Flow<List<VaultMediaItem>>

    @Query("SELECT COUNT(*) FROM vault_media WHERE mediaType = :type AND isTrash = 0")
    fun countByType(type: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultMediaItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VaultMediaItem>)

    @Update
    suspend fun update(item: VaultMediaItem)

    @Query("UPDATE vault_media SET isFavorite = :isFav WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFav: Boolean)

    @Query("UPDATE vault_media SET lastPlayedPositionMs = :positionMs WHERE id = :id")
    suspend fun updateLastPlayedPosition(id: Long, positionMs: Long)

    // Trash operations (Recycle Bin)
    @Query("SELECT * FROM vault_media WHERE isTrash = 1 ORDER BY trashTimestamp DESC")
    fun getTrashMedia(): Flow<List<VaultMediaItem>>

    @Query("SELECT COUNT(*) FROM vault_media WHERE isTrash = 1")
    fun countTrash(): Flow<Int>

    @Query("UPDATE vault_media SET isTrash = 1, trashTimestamp = :timestamp WHERE id = :id")
    suspend fun moveToTrash(id: Long, timestamp: Long)

    @Query("UPDATE vault_media SET isTrash = 1, trashTimestamp = :timestamp WHERE id IN (:ids)")
    suspend fun moveToTrashBatch(ids: List<Long>, timestamp: Long)

    @Query("UPDATE vault_media SET isTrash = 0, trashTimestamp = 0 WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    @Query("UPDATE vault_media SET isTrash = 0, trashTimestamp = 0 WHERE id IN (:ids)")
    suspend fun restoreFromTrashBatch(ids: List<Long>)

    @Query("SELECT * FROM vault_media WHERE isTrash = 1")
    suspend fun getTrashMediaList(): List<VaultMediaItem>

    @Query("SELECT * FROM vault_media WHERE isTrash = 1 AND trashTimestamp < :cutoffTimestamp")
    suspend fun getTrashOlderThan(cutoffTimestamp: Long): List<VaultMediaItem>

    @Query("DELETE FROM vault_media WHERE isTrash = 1 AND trashTimestamp < :cutoffTimestamp")
    suspend fun purgeTrashOlderThan(cutoffTimestamp: Long)

    @Delete
    suspend fun delete(item: VaultMediaItem)

    @Query("DELETE FROM vault_media WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vault_media WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM vault_media WHERE isTrash = 1")
    suspend fun emptyTrash()

    @Query("SELECT DISTINCT folderName FROM vault_media WHERE folderName != '' AND isTrash = 0 ORDER BY folderName ASC")
    fun getAllFolders(): Flow<List<String>>

    @Query("SELECT * FROM vault_media WHERE folderName = :folderName AND isTrash = 0 ORDER BY dateAdded DESC")
    fun getMediaByFolder(folderName: String): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE mediaType IN ('DOCUMENT', 'NOTE') AND isTrash = 0 ORDER BY dateAdded DESC")
    fun getDocumentsAndNotes(): Flow<List<VaultMediaItem>>

    // Source filtering per Spec Section 44
    @Query("SELECT * FROM vault_media WHERE sourceId = :sourceId AND isTrash = 0 ORDER BY dateAdded DESC")
    fun getMediaBySource(sourceId: String): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE sourceId = :sourceId AND mediaType = :type AND isTrash = 0 ORDER BY dateAdded DESC")
    fun getMediaBySourceAndType(sourceId: String, type: String): Flow<List<VaultMediaItem>>

    @Query("SELECT COUNT(*) FROM vault_media WHERE sourceId = :sourceId AND isTrash = 0")
    suspend fun countBySource(sourceId: String): Int

    @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM vault_media WHERE sourceId = :sourceId AND isTrash = 0")
    suspend fun totalBytesBySource(sourceId: String): Long

    // Duration range queries per Spec Section 6.1, Section 7 (LV-01..LV-04) and Code Pack E
    @Query("SELECT * FROM vault_media WHERE mediaType = 'VIDEO' AND isTrash = 0 AND durationMs >= :minMs AND durationMs < :maxMs ORDER BY durationMs ASC")
    fun getVideosByDurationRange(minMs: Long, maxMs: Long): Flow<List<VaultMediaItem>>

    @Query("SELECT COUNT(*) FROM vault_media WHERE mediaType = 'VIDEO' AND isTrash = 0 AND durationMs >= :minMs AND durationMs < :maxMs")
    fun countVideosByDurationRange(minMs: Long, maxMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM vault_media WHERE mediaType = 'VIDEO' AND isTrash = 0 AND dateAdded > (SELECT dateAdded FROM vault_media WHERE id = :id)")
    suspend fun indexOfVideo(id: Long): Int?

    @Query("UPDATE vault_media SET folderName = :folderName WHERE id IN (:ids)")
    suspend fun updateFolderForIds(ids: List<Long>, folderName: String)

    @Query("UPDATE vault_media SET isFavorite = :isFav WHERE id IN (:ids)")
    suspend fun updateFavoriteForIds(ids: List<Long>, isFav: Boolean)

    @Query("DELETE FROM vault_media")
    suspend fun clearAll()

    // Duplicate detection queries per Master Spec 04 §X-E
    @Query("SELECT fileSizeBytes FROM vault_media WHERE fileSizeBytes > 0 AND isTrash = 0 GROUP BY fileSizeBytes HAVING COUNT(*) > 1")
    suspend fun getSizeCollisions(): List<Long>

    @Query("SELECT * FROM vault_media WHERE fileSizeBytes = :sizeBytes AND isTrash = 0")
    suspend fun getBySize(sizeBytes: Long): List<VaultMediaItem>

    @Query("SELECT * FROM vault_media WHERE id IN (:ids)")
    suspend fun getMediaByIds(ids: List<Long>): List<VaultMediaItem>

    @Query("UPDATE vault_media SET partialHash = :hash WHERE id = :id")
    suspend fun updatePartialHash(id: Long, hash: String)

    @Query("UPDATE vault_media SET tagsCsv = :tagsCsv WHERE id = :id")
    suspend fun updateTags(id: Long, tagsCsv: String)

    @Query("UPDATE vault_media SET tagsCsv = :tagsCsv WHERE id IN (:ids)")
    suspend fun updateTagsForIds(ids: List<Long>, tagsCsv: String)

    @Query(
        """
        SELECT vault_media.* FROM vault_media
        JOIN vault_media_fts ON vault_media.rowid = vault_media_fts.rowid
        WHERE vault_media_fts MATCH :ftsQuery AND vault_media.isTrash = 0
        ORDER BY vault_media.dateAdded DESC
        """
    )
    suspend fun searchMediaFts(ftsQuery: String): List<VaultMediaItem>

    @Query("UPDATE vault_media SET uriString = :newUriString, fileSizeBytes = :newSizeBytes, isEncryptedInternal = :isEncryptedInternal WHERE id = :id")
    suspend fun updateStorageLocation(id: Long, newUriString: String, newSizeBytes: Long, isEncryptedInternal: Boolean)

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 AND isEncryptedInternal = 0")
    suspend fun getUnencryptedActiveMedia(): List<VaultMediaItem>

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 AND isEncryptedInternal = 1 ORDER BY RANDOM() LIMIT :limit")
    suspend fun getSampledEncryptedMedia(limit: Int): List<VaultMediaItem>

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 ORDER BY dateAdded DESC LIMIT :limit")
    fun getMediaWindowed(limit: Int): Flow<List<VaultMediaItem>>

    @Query("SELECT COUNT(*) FROM vault_media WHERE isTrash = 0")
    fun getTotalActiveCount(): Flow<Int>

    @Query("SELECT * FROM vault_media WHERE mediaType = 'NOTE' AND isTrash = 0")
    suspend fun getActiveNotes(): List<VaultMediaItem>

    @Query("UPDATE vault_media SET originalPathOrUri = '' WHERE id IN (:ids)")
    suspend fun clearOriginalSourceUris(ids: List<Long>)

    @Query(
        """
        SELECT mediaType, COUNT(*) AS itemCount, COALESCE(SUM(fileSizeBytes), 0) AS totalBytes
        FROM vault_media
        WHERE isTrash = 0
        GROUP BY mediaType
        """
    )
    fun observeTypeCountsAndBytes(): Flow<List<TypeCountBytes>>

    @Query("SELECT * FROM vault_media WHERE mediaType = :type AND isTrash = 0 ORDER BY dateAdded DESC LIMIT :limit OFFSET :offset")
    suspend fun getPagedMediaByType(type: String, limit: Int, offset: Int): List<VaultMediaItem>

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 AND isFavorite = 1 ORDER BY dateAdded DESC LIMIT :limit")
    fun getFavoriteMediaWindow(limit: Int = 12): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 ORDER BY dateAdded DESC LIMIT :limit")
    fun getRecentMediaWindow(limit: Int = 12): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE isTrash = 0 AND lastPlayedPositionMs > 0 AND mediaType IN ('VIDEO', 'AUDIO') ORDER BY dateAdded DESC LIMIT :limit")
    fun getContinuePlayingWindow(limit: Int = 10): Flow<List<VaultMediaItem>>

    @Query("UPDATE vault_media SET directoryId = :directoryId, folderName = :folderName WHERE id IN (:ids)")
    suspend fun updateDirectoryAndFolderForIds(ids: List<Long>, directoryId: Long?, folderName: String)

    @Query("UPDATE vault_media SET directoryId = :directoryId, folderName = :newFolderName WHERE directoryId = :directoryId")
    suspend fun updateFolderNameForDirectory(directoryId: Long, newFolderName: String)

    @Query("UPDATE vault_media SET fileName = :newName WHERE id = :id")
    suspend fun updateFileName(id: Long, newName: String)

    @Query("UPDATE vault_media SET lastViewedAt = :timestamp WHERE id = :id")
    suspend fun updateLastViewedAt(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE vault_media SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun updateLastPlayedAt(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE vault_media SET contentSha256 = :sha256 WHERE id = :id")
    suspend fun updateContentSha256(id: Long, sha256: String)

    @Query("SELECT * FROM vault_media WHERE contentSha256 = :sha256 AND isTrash = 0 LIMIT 1")
    suspend fun findActiveBySha256(sha256: String): VaultMediaItem?

    @Query("SELECT * FROM vault_media WHERE directoryId = :directoryId AND isTrash = 0 ORDER BY dateAdded DESC")
    fun observeByDirectory(directoryId: Long): Flow<List<VaultMediaItem>>

    @Query("SELECT * FROM vault_media WHERE directoryId = :directoryId AND isTrash = 0")
    suspend fun getByDirectoryOnce(directoryId: Long): List<VaultMediaItem>

    @Query("SELECT * FROM vault_media WHERE directoryId = :directoryId AND LOWER(fileName) = LOWER(:fileName) AND isTrash = 0 LIMIT 1")
    suspend fun findInDirectoryByName(directoryId: Long, fileName: String): VaultMediaItem?

    @Query("UPDATE vault_media SET directoryId = :directoryId, folderName = :newFolderName WHERE LOWER(folderName) = LOWER(:oldFolderName)")
    suspend fun updateDirectoryAndFolderByFolderName(oldFolderName: String, directoryId: Long?, newFolderName: String)

    @Query(
        """
        UPDATE vault_media
        SET uriString = :uriString, fileName = :fileName, mimeType = :mimeType,
            fileSizeBytes = :fileSizeBytes, width = :width, height = :height,
            contentSha256 = :contentSha256, isEncryptedInternal = :isEncryptedInternal
        WHERE id = :id
        """
    )
    suspend fun updateReplacedMedia(
        id: Long,
        uriString: String,
        fileName: String,
        mimeType: String,
        fileSizeBytes: Long,
        width: Int,
        height: Int,
        contentSha256: String?,
        isEncryptedInternal: Boolean
    )
}

data class TypeCountBytes(
    val mediaType: String,
    val itemCount: Int,
    val totalBytes: Long
)
