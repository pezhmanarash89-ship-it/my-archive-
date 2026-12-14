package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE recordId = :recordId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeForRecord(recordId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE transactionId = :transactionId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeForTransaction(transactionId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAllActive(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getById(id: Long): AttachmentEntity?

    @Query("SELECT * FROM attachments WHERE recordId = :recordId AND isDeleted = 0")
    suspend fun getForRecordSync(recordId: Long): List<AttachmentEntity>

    @Query("SELECT * FROM attachments")
    suspend fun getAllSync(): List<AttachmentEntity>

    @Query("SELECT COUNT(*) FROM attachments WHERE isDeleted = 0")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM attachments WHERE storedRelativePath = :path AND id != :excludeId")
    suspend fun countByPathExcluding(path: String, excludeId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: AttachmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attachments: List<AttachmentEntity>)

    @Update
    suspend fun update(attachment: AttachmentEntity)

    @Query("UPDATE attachments SET fileName = :newName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, newName: String, updatedAt: Long)

    @Query("UPDATE attachments SET caption = :caption, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCaption(id: Long, caption: String, updatedAt: Long)

    @Query("UPDATE attachments SET isDeleted = :deleted, updatedAt = :updatedAt WHERE recordId = :recordId")
    suspend fun setDeletedForRecord(recordId: Long, deleted: Boolean, updatedAt: Long)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()
}
