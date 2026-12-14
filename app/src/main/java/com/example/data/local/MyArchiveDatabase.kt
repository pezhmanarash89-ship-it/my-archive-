package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AppSettingsDao
import com.example.data.local.dao.AttachmentDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.CustomFieldDao
import com.example.data.local.dao.FinanceDao
import com.example.data.local.dao.RecordDao
import com.example.data.local.dao.SearchDao
import com.example.data.local.dao.TagDao
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.data.local.entity.CustomFieldValueEntity
import com.example.data.local.entity.FinancialTransactionEntity
import com.example.data.local.entity.RecentSearchEntity
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.RecordLinkEntity
import com.example.data.local.entity.RecordTagCrossRef
import com.example.data.local.entity.TagEntity
import com.example.data.local.entity.TransactionRecordLinkEntity

@Database(
    entities = [
        CategoryEntity::class,
        RecordEntity::class,
        CustomFieldDefinitionEntity::class,
        CustomFieldValueEntity::class,
        AttachmentEntity::class,
        FinancialTransactionEntity::class,
        TransactionRecordLinkEntity::class,
        RecordLinkEntity::class,
        TagEntity::class,
        RecordTagCrossRef::class,
        RecentSearchEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MyArchiveDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun recordDao(): RecordDao
    abstract fun customFieldDao(): CustomFieldDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun financeDao(): FinanceDao
    abstract fun tagDao(): TagDao
    abstract fun searchDao(): SearchDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        const val DATABASE_NAME = "my_archive_db"

        // Example non-destructive migration scaffold for future schema upgrades
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Non-destructive upgrade placeholder
            }
        }

        fun create(context: Context): MyArchiveDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MyArchiveDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
