package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isDeleted = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeAllActive(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeNonArchived(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND isArchived = 0 AND isFavorite = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeFavorites(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE isDeleted = 0 AND isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    fun observeById(id: Long): Flow<CategoryEntity?>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories")
    suspend fun getAllSync(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE parentId = :parentId AND isDeleted = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getChildrenSync(parentId: Long): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE parentId IS NULL AND isDeleted = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getRootCategoriesSync(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories WHERE isDeleted = 0 AND isArchived = 0")
    fun observeCount(): Flow<Int>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM categories WHERE (:parentId IS NULL AND parentId IS NULL) OR parentId = :parentId")
    suspend fun nextSortOrder(parentId: Long?): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("UPDATE categories SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, updatedAt: Long)

    @Query("UPDATE categories SET parentId = :newParentId, updatedAt = :updatedAt WHERE parentId = :oldParentId")
    suspend fun reparentChildren(oldParentId: Long, newParentId: Long?, updatedAt: Long)

    @Query("UPDATE categories SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}
