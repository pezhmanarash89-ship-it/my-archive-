package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.RecentSearchEntity
import com.example.data.local.entity.RecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 12")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRecentSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteRecentSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    @Query(
        """
        SELECT DISTINCT r.* FROM records r
        LEFT JOIN categories c ON r.categoryId = c.id
        LEFT JOIN custom_field_values cfv ON cfv.recordId = r.id
        LEFT JOIN record_tags rt ON rt.recordId = r.id
        LEFT JOIN tags t ON rt.tagId = t.id
        WHERE r.isDeleted = 0
          AND (:includeArchived = 1 OR r.isArchived = 0)
          AND (
              :query = ''
              OR r.title LIKE '%' || :query || '%'
              OR r.description LIKE '%' || :query || '%'
              OR COALESCE(c.name, '') LIKE '%' || :query || '%'
              OR COALESCE(cfv.value, '') LIKE '%' || :query || '%'
              OR COALESCE(t.name, '') LIKE '%' || :query || '%'
          )
        ORDER BY r.updatedAt DESC
        LIMIT 250
        """
    )
    suspend fun searchRecords(query: String, includeArchived: Boolean): List<RecordEntity>
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsSync(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}
