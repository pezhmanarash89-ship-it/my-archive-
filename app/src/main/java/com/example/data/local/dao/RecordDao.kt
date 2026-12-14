package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.RecordLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    @Query("SELECT * FROM records WHERE isDeleted = 0 AND isArchived = 0 ORDER BY updatedAt DESC")
    fun observeAllActive(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAllNonDeleted(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE isDeleted = 0 AND isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE isDeleted = 0 AND isArchived = 0 ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentCreated(limit: Int = 6): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE isDeleted = 0 AND isArchived = 0 ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecentlyModified(limit: Int = 6): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE categoryId IN (:categoryIds) AND isDeleted = 0 AND isArchived = 0 ORDER BY updatedAt DESC")
    fun observeByCategories(categoryIds: List<Long>): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE categoryId IS NULL AND isDeleted = 0 AND isArchived = 0 ORDER BY updatedAt DESC")
    fun observeUncategorized(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE id = :id")
    fun observeById(id: Long): Flow<RecordEntity?>

    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun getById(id: Long): RecordEntity?

    @Query("SELECT * FROM records")
    suspend fun getAllSync(): List<RecordEntity>

    @Query("SELECT COUNT(*) FROM records WHERE isDeleted = 0 AND isArchived = 0")
    fun observeActiveCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: RecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<RecordEntity>)

    @Update
    suspend fun update(record: RecordEntity)

    @Query("UPDATE records SET categoryId = :newCategoryId, updatedAt = :updatedAt WHERE categoryId = :oldCategoryId")
    suspend fun moveRecordsToCategory(oldCategoryId: Long, newCategoryId: Long?, updatedAt: Long)

    @Query("UPDATE records SET categoryId = :newCategoryId, updatedAt = :updatedAt WHERE id = :recordId")
    suspend fun moveRecord(recordId: Long, newCategoryId: Long?, updatedAt: Long)

    @Query("UPDATE records SET isDeleted = 1, deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long)

    @Query("UPDATE records SET isDeleted = 0, deletedAt = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restoreFromTrash(id: Long, updatedAt: Long)

    @Query("UPDATE records SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, updatedAt: Long)

    @Query("UPDATE records SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM records WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM records WHERE isDeleted = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM records")
    suspend fun deleteAll()

    // Many-to-Many Record Links
    @Query(
        """
        SELECT r.* FROM records r
        INNER JOIN record_links l
            ON (l.sourceRecordId = :recordId AND l.targetRecordId = r.id)
            OR (l.targetRecordId = :recordId AND l.sourceRecordId = r.id)
        WHERE r.isDeleted = 0
        ORDER BY r.updatedAt DESC
        """
    )
    fun observeLinkedRecords(recordId: Long): Flow<List<RecordEntity>>

    @Query("SELECT * FROM record_links")
    suspend fun getAllLinksSync(): List<RecordLinkEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLink(link: RecordLinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllLinks(links: List<RecordLinkEntity>)

    @Query(
        """
        DELETE FROM record_links
        WHERE (sourceRecordId = :a AND targetRecordId = :b)
           OR (sourceRecordId = :b AND targetRecordId = :a)
        """
    )
    suspend fun removeLinkBetween(a: Long, b: Long)

    @Query("DELETE FROM record_links")
    suspend fun deleteAllLinks()
}
