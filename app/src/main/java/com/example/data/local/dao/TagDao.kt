package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.RecordTagCrossRef
import com.example.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query(
        """
        SELECT t.* FROM tags t
        INNER JOIN record_tags rt ON rt.tagId = t.id
        WHERE rt.recordId = :recordId
        ORDER BY t.name ASC
        """
    )
    fun observeTagsForRecord(recordId: Long): Flow<List<TagEntity>>

    @Query(
        """
        SELECT r.* FROM records r
        INNER JOIN record_tags rt ON rt.recordId = r.id
        WHERE rt.tagId = :tagId AND r.isDeleted = 0
        ORDER BY r.updatedAt DESC
        """
    )
    fun observeRecordsWithTag(tagId: Long): Flow<List<RecordEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAllSync(): List<TagEntity>

    @Query("SELECT * FROM record_tags")
    suspend fun getAllRecordTagsSync(): List<RecordTagCrossRef>

    @Query("SELECT tagId FROM record_tags WHERE recordId = :recordId")
    suspend fun getTagIdsForRecordSync(recordId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Update
    suspend fun update(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun attachTag(crossRef: RecordTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRecordTags(crossRefs: List<RecordTagCrossRef>)

    @Query("DELETE FROM record_tags WHERE recordId = :recordId AND tagId = :tagId")
    suspend fun detachTag(recordId: Long, tagId: Long)

    @Query("DELETE FROM record_tags WHERE recordId = :recordId")
    suspend fun clearTagsForRecord(recordId: Long)

    @Query("DELETE FROM record_tags")
    suspend fun deleteAllRecordTags()

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
}
