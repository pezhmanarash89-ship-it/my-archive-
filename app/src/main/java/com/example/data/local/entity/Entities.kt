package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["parentId"]),
        Index(value = ["name"]),
        Index(value = ["isArchived"]),
        Index(value = ["isDeleted"]),
        Index(value = ["isFavorite"])
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val parentId: Long? = null,
    val name: String,
    val description: String = "",
    val iconName: String = "folder",
    val colorHex: Long = 0xFF263D58L,
    val sortOrder: Int = 0,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "records",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["title"]),
        Index(value = ["isDeleted"]),
        Index(value = ["isArchived"]),
        Index(value = ["isFavorite"]),
        Index(value = ["createdAt"]),
        Index(value = ["updatedAt"]),
        Index(value = ["eventDate"]),
        Index(value = ["monetaryAmount"])
    ]
)
data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long? = null,
    val title: String,
    val description: String = "",
    val eventDate: Long? = null,
    val monetaryAmount: Long? = null,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_field_definitions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["sortOrder"])
    ]
)
data class CustomFieldDefinitionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val name: String,
    val fieldType: String,
    val optionsJson: String = "[]",
    val defaultValue: String = "",
    val isRequired: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_field_values",
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CustomFieldDefinitionEntity::class,
            parentColumns = ["id"],
            childColumns = ["fieldDefinitionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recordId"]),
        Index(value = ["fieldDefinitionId"]),
        Index(value = ["recordId", "fieldDefinitionId"], unique = true),
        Index(value = ["value"])
    ]
)
data class CustomFieldValueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long,
    val fieldDefinitionId: Long,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = FinancialTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["recordId"]),
        Index(value = ["transactionId"]),
        Index(value = ["attachmentType"]),
        Index(value = ["isDeleted"])
    ]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long? = null,
    val transactionId: Long? = null,
    val fileName: String,
    val storedRelativePath: String,
    val thumbnailRelativePath: String? = null,
    val mimeType: String,
    val attachmentType: String,
    val fileSizeBytes: Long,
    val caption: String = "",
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "financial_transactions",
    indices = [
        Index(value = ["type"]),
        Index(value = ["transactionDate"]),
        Index(value = ["financialCategory"]),
        Index(value = ["isDeleted"]),
        Index(value = ["amount"])
    ]
)
data class FinancialTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val amount: Long,
    val type: String,
    val transactionDate: Long,
    val financialCategory: String,
    val paymentMethod: String,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transaction_record_links",
    primaryKeys = ["transactionId", "recordId"],
    foreignKeys = [
        ForeignKey(
            entity = FinancialTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["recordId"])
    ]
)
data class TransactionRecordLinkEntity(
    val transactionId: Long,
    val recordId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "record_links",
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceRecordId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetRecordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sourceRecordId"]),
        Index(value = ["targetRecordId"]),
        Index(value = ["sourceRecordId", "targetRecordId"], unique = true)
    ]
)
data class RecordLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceRecordId: Long,
    val targetRecordId: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["name"], unique = true)
    ]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF263D58L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "record_tags",
    primaryKeys = ["recordId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recordId"]),
        Index(value = ["tagId"])
    ]
)
data class RecordTagCrossRef(
    val recordId: Long,
    val tagId: Long
)

@Entity(
    tableName = "recent_searches",
    indices = [
        Index(value = ["query"], unique = true),
        Index(value = ["searchedAt"])
    ]
)
data class RecentSearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val themeMode: String = "LIGHT",
    val dateFormat: String = "LONG",
    val numeralMode: String = "PERSIAN",
    val currencyUnit: String = "TOMAN",
    val customCurrencyLabel: String = "",
    val isPinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val isBiometricEnabled: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
