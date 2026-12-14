package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.data.local.entity.CustomFieldValueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomFieldDao {
    @Query("SELECT * FROM custom_field_definitions WHERE categoryId = :categoryId ORDER BY sortOrder ASC, id ASC")
    fun observeDefinitionsForCategory(categoryId: Long): Flow<List<CustomFieldDefinitionEntity>>

    @Query("SELECT * FROM custom_field_definitions WHERE categoryId IN (:categoryIds) ORDER BY categoryId ASC, sortOrder ASC, id ASC")
    fun observeDefinitionsForCategories(categoryIds: List<Long>): Flow<List<CustomFieldDefinitionEntity>>

    @Query("SELECT * FROM custom_field_definitions WHERE categoryId = :categoryId ORDER BY sortOrder ASC, id ASC")
    suspend fun getDefinitionsForCategorySync(categoryId: Long): List<CustomFieldDefinitionEntity>

    @Query("SELECT * FROM custom_field_definitions WHERE id = :id")
    suspend fun getDefinitionById(id: Long): CustomFieldDefinitionEntity?

    @Query("SELECT * FROM custom_field_definitions")
    suspend fun getAllDefinitionsSync(): List<CustomFieldDefinitionEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM custom_field_definitions WHERE categoryId = :categoryId")
    suspend fun nextSortOrder(categoryId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDefinition(definition: CustomFieldDefinitionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDefinitions(definitions: List<CustomFieldDefinitionEntity>)

    @Update
    suspend fun updateDefinition(definition: CustomFieldDefinitionEntity)

    @Query("UPDATE custom_field_definitions SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM custom_field_definitions WHERE id = :id")
    suspend fun deleteDefinitionById(id: Long)

    @Query("DELETE FROM custom_field_definitions")
    suspend fun deleteAllDefinitions()

    // Values
    @Query("SELECT * FROM custom_field_values WHERE recordId = :recordId")
    fun observeValuesForRecord(recordId: Long): Flow<List<CustomFieldValueEntity>>

    @Query("SELECT * FROM custom_field_values WHERE recordId = :recordId")
    suspend fun getValuesForRecordSync(recordId: Long): List<CustomFieldValueEntity>

    @Query("SELECT * FROM custom_field_values")
    suspend fun getAllValuesSync(): List<CustomFieldValueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertValue(value: CustomFieldValueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllValues(values: List<CustomFieldValueEntity>)

    @Query("DELETE FROM custom_field_values WHERE recordId = :recordId AND fieldDefinitionId = :definitionId")
    suspend fun deleteValue(recordId: Long, definitionId: Long)

    @Query("DELETE FROM custom_field_values")
    suspend fun deleteAllValues()
}
