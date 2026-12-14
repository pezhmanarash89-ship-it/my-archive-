package com.example.data.repository

import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.MyArchiveDatabase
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
import com.example.data.storage.AttachmentStorageManager
import com.example.domain.model.AttachmentType
import com.example.domain.model.CategoryBreadcrumb
import com.example.domain.model.CategoryDeleteAction
import com.example.domain.model.CustomFieldType
import com.example.domain.model.DashboardStats
import com.example.domain.model.SearchFilter
import com.example.domain.model.SearchResultItem
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.io.File

class ArchiveRepository(
    private val database: MyArchiveDatabase,
    private val storageManager: AttachmentStorageManager
) {
    private val categoryDao = database.categoryDao()
    private val recordDao = database.recordDao()
    private val customFieldDao = database.customFieldDao()
    private val attachmentDao = database.attachmentDao()
    private val financeDao = database.financeDao()
    private val tagDao = database.tagDao()
    private val searchDao = database.searchDao()

    // Dashboard
    private val entityCountsFlow = combine(
        categoryDao.observeCount(),
        recordDao.observeActiveCount(),
        attachmentDao.observeCount()
    ) { cats, recs, atts -> Triple(cats, recs, atts) }

    private val financeCountsFlow = combine(
        financeDao.observeCount(),
        financeDao.observeTotalIncome(),
        financeDao.observeTotalExpense()
    ) { txCount, income, expense -> Triple(txCount, income, expense) }

    val dashboardStats: Flow<DashboardStats> = combine(
        entityCountsFlow,
        financeCountsFlow
    ) { counts, fin ->
        DashboardStats(
            totalCategories = counts.first,
            totalRecords = counts.second,
            totalAttachments = counts.third,
            totalTransactions = fin.first,
            totalIncome = fin.second,
            totalExpense = fin.third
        )
    }

    val nonArchivedCategories: Flow<List<CategoryEntity>> = categoryDao.observeNonArchived()
    val allActiveCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllActive()
    val favoriteCategories: Flow<List<CategoryEntity>> = categoryDao.observeFavorites()
    val archivedCategories: Flow<List<CategoryEntity>> = categoryDao.observeArchived()

    val recentCreatedRecords: Flow<List<RecordEntity>> = recordDao.observeRecentCreated(6)
    val recentlyModifiedRecords: Flow<List<RecordEntity>> = recordDao.observeRecentlyModified(6)
    val allActiveRecords: Flow<List<RecordEntity>> = recordDao.observeAllActive()
    val archivedRecords: Flow<List<RecordEntity>> = recordDao.observeArchived()
    val trashedRecords: Flow<List<RecordEntity>> = recordDao.observeTrash()

    val allActiveAttachments: Flow<List<AttachmentEntity>> = attachmentDao.observeAllActive()
    val allActiveTransactions: Flow<List<FinancialTransactionEntity>> = financeDao.observeAllActive()
    val trashedTransactions: Flow<List<FinancialTransactionEntity>> = financeDao.observeTrash()
    val totalIncome: Flow<Long> = financeDao.observeTotalIncome()
    val totalExpense: Flow<Long> = financeDao.observeTotalExpense()

    val allTags: Flow<List<TagEntity>> = tagDao.observeAll()
    val recentSearches: Flow<List<RecentSearchEntity>> = searchDao.observeRecentSearches()

    // Categories
    fun observeCategory(id: Long): Flow<CategoryEntity?> = categoryDao.observeById(id)

    suspend fun getCategoryById(id: Long): CategoryEntity? = categoryDao.getById(id)

    suspend fun getAllCategoriesSync(): List<CategoryEntity> = categoryDao.getAllSync()

    suspend fun createCategory(
        name: String,
        parentId: Long?,
        description: String = "",
        iconName: String = "folder",
        colorHex: Long = 0xFF263D58L,
        isFavorite: Boolean = false
    ): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "نام دسته‌بندی نمی‌تواند خالی باشد" }
        val now = System.currentTimeMillis()
        val sortOrder = categoryDao.nextSortOrder(parentId)
        return categoryDao.insert(
            CategoryEntity(
                parentId = parentId,
                name = trimmed,
                description = description.trim(),
                iconName = iconName,
                colorHex = colorHex,
                sortOrder = sortOrder,
                isFavorite = isFavorite,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateCategory(
        id: Long,
        name: String,
        newParentId: Long?,
        description: String,
        iconName: String,
        colorHex: Long,
        isFavorite: Boolean
    ): Result<Unit> = runCatching {
        val existing = categoryDao.getById(id)
            ?: throw IllegalArgumentException("دسته‌بندی یافت نشد")
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "نام دسته‌بندی نمی‌تواند خالی باشد" }

        if (newParentId != null) {
            require(!wouldCreateCycle(id, newParentId)) {
                "انتقال دسته‌بندی به زیرمجموعه خودش امکان‌پذیر نیست"
            }
        }

        categoryDao.update(
            existing.copy(
                name = trimmed,
                parentId = newParentId,
                description = description.trim(),
                iconName = iconName,
                colorHex = colorHex,
                isFavorite = isFavorite,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun moveCategory(categoryId: Long, newParentId: Long?): Result<Unit> = runCatching {
        val existing = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("دسته‌بندی یافت نشد")
        if (newParentId != null && wouldCreateCycle(categoryId, newParentId)) {
            throw IllegalStateException("رابطه چرخشی در دسته‌بندی مجاز نیست")
        }
        categoryDao.update(
            existing.copy(
                parentId = newParentId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun wouldCreateCycle(categoryId: Long, candidateParentId: Long): Boolean {
        if (categoryId == candidateParentId) return true
        val all = categoryDao.getAllSync().associateBy { it.id }
        var cursor: Long? = candidateParentId
        val visited = HashSet<Long>()
        while (cursor != null) {
            if (cursor == categoryId) return true
            if (!visited.add(cursor)) return true
            cursor = all[cursor]?.parentId
        }
        return false
    }

    suspend fun getBreadcrumbs(categoryId: Long?): List<CategoryBreadcrumb> {
        if (categoryId == null) return emptyList()
        val all = categoryDao.getAllSync().associateBy { it.id }
        val result = ArrayList<CategoryBreadcrumb>()
        var cursor: Long? = categoryId
        val guard = HashSet<Long>()
        while (cursor != null && guard.add(cursor)) {
            val cat = all[cursor] ?: break
            result.add(CategoryBreadcrumb(cat.id, cat.name))
            cursor = cat.parentId
        }
        return result.reversed()
    }

    suspend fun getDescendantCategoryIds(rootId: Long): List<Long> {
        val all = categoryDao.getAllSync().filter { !it.isDeleted }
        val childrenMap = all.groupBy { it.parentId }
        val result = ArrayList<Long>()
        val queue = ArrayDeque<Long>()
        queue.add(rootId)
        val visited = HashSet<Long>()
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (visited.add(current)) {
                result.add(current)
                childrenMap[current]?.forEach { child ->
                    queue.add(child.id)
                }
            }
        }
        return result
    }

    fun observeRecordsInCategoryTree(categoryId: Long): Flow<List<RecordEntity>> {
        return categoryDao.observeNonArchived().flatMapLatest { all ->
            val childrenMap = all.groupBy { it.parentId }
            val ids = ArrayList<Long>()
            val queue = ArrayDeque<Long>()
            queue.add(categoryId)
            val visited = HashSet<Long>()
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                if (visited.add(cur)) {
                    ids.add(cur)
                    childrenMap[cur]?.forEach { queue.add(it.id) }
                }
            }
            if (ids.isEmpty()) flowOf(emptyList()) else recordDao.observeByCategories(ids)
        }
    }

    fun observeUncategorizedRecords(): Flow<List<RecordEntity>> = recordDao.observeUncategorized()

    suspend fun reorderCategories(orderedIds: List<Long>) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                categoryDao.updateSortOrder(id, index, now)
            }
        }
    }

    suspend fun swapCategoryOrder(firstId: Long, secondId: Long) {
        val first = categoryDao.getById(firstId) ?: return
        val second = categoryDao.getById(secondId) ?: return
        val now = System.currentTimeMillis()
        database.withTransaction {
            categoryDao.updateSortOrder(first.id, second.sortOrder, now)
            categoryDao.updateSortOrder(second.id, first.sortOrder, now)
        }
    }

    suspend fun setCategoryArchived(categoryId: Long, archived: Boolean) {
        categoryDao.setArchived(categoryId, archived, System.currentTimeMillis())
    }

    suspend fun deleteCategorySafely(categoryId: Long, action: CategoryDeleteAction) {
        val category = categoryDao.getById(categoryId) ?: return
        val now = System.currentTimeMillis()
        if (action == CategoryDeleteAction.ARCHIVE_INSTEAD) {
            categoryDao.setArchived(categoryId, true, now)
            return
        }
        val targetParentId = when (action) {
            CategoryDeleteAction.MOVE_TO_PARENT -> category.parentId
            CategoryDeleteAction.MOVE_TO_ROOT -> null
            CategoryDeleteAction.ARCHIVE_INSTEAD -> return
        }
        database.withTransaction {
            // Re-parent child categories and move records safely so nothing is lost
            categoryDao.reparentChildren(categoryId, targetParentId, now)
            recordDao.moveRecordsToCategory(categoryId, targetParentId, now)
            categoryDao.deleteById(categoryId)
        }
    }

    // Custom Fields
    fun observeCustomFieldsForCategory(categoryId: Long): Flow<List<CustomFieldDefinitionEntity>> =
        customFieldDao.observeDefinitionsForCategory(categoryId)

    suspend fun getEffectiveCustomFieldsForCategory(categoryId: Long?): List<CustomFieldDefinitionEntity> {
        if (categoryId == null) return emptyList()
        val allCats = categoryDao.getAllSync().associateBy { it.id }
        val chain = ArrayList<Long>()
        var cursor: Long? = categoryId
        val visited = HashSet<Long>()
        while (cursor != null && visited.add(cursor)) {
            chain.add(cursor)
            cursor = allCats[cursor]?.parentId
        }
        // Parent fields first, then child category's own fields
        val orderedChain = chain.reversed()
        val result = ArrayList<CustomFieldDefinitionEntity>()
        for (catId in orderedChain) {
            result.addAll(customFieldDao.getDefinitionsForCategorySync(catId))
        }
        return result
    }

    suspend fun saveCustomFieldDefinition(
        id: Long?,
        categoryId: Long,
        name: String,
        fieldType: CustomFieldType,
        options: List<String>,
        defaultValue: String,
        isRequired: Boolean
    ): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "نام فیلد نمی‌تواند خالی باشد" }
        val optionsJson = JSONArray(options.map { it.trim() }.filter { it.isNotEmpty() }).toString()
        val now = System.currentTimeMillis()
        return if (id == null || id == 0L) {
            val sortOrder = customFieldDao.nextSortOrder(categoryId)
            customFieldDao.insertDefinition(
                CustomFieldDefinitionEntity(
                    categoryId = categoryId,
                    name = trimmed,
                    fieldType = fieldType.name,
                    optionsJson = optionsJson,
                    defaultValue = defaultValue,
                    isRequired = isRequired,
                    sortOrder = sortOrder,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val existing = customFieldDao.getDefinitionById(id)
                ?: throw IllegalArgumentException("فیلد یافت نشد")
            // Changing definition preserves existing CustomFieldValueEntity records untouched
            customFieldDao.updateDefinition(
                existing.copy(
                    name = trimmed,
                    fieldType = fieldType.name,
                    optionsJson = optionsJson,
                    defaultValue = defaultValue,
                    isRequired = isRequired,
                    updatedAt = now
                )
            )
            id
        }
    }

    suspend fun reorderCustomFields(orderedIds: List<Long>) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                customFieldDao.updateSortOrder(id, index, now)
            }
        }
    }

    suspend fun deleteCustomFieldDefinition(id: Long) {
        customFieldDao.deleteDefinitionById(id)
    }

    fun observeFieldValuesForRecord(recordId: Long): Flow<List<CustomFieldValueEntity>> =
        customFieldDao.observeValuesForRecord(recordId)

    suspend fun getFieldValuesForRecordSync(recordId: Long): List<CustomFieldValueEntity> =
        customFieldDao.getValuesForRecordSync(recordId)

    // Records
    fun observeRecord(recordId: Long): Flow<RecordEntity?> = recordDao.observeById(recordId)

    suspend fun getRecordById(recordId: Long): RecordEntity? = recordDao.getById(recordId)

    suspend fun saveRecord(
        recordId: Long?,
        categoryId: Long?,
        title: String,
        description: String,
        eventDate: Long?,
        monetaryAmount: Long?,
        isFavorite: Boolean,
        customFieldValues: Map<Long, String>,
        tagIds: Set<Long>
    ): Long {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "عنوان رکورد الزامی است" }
        val now = System.currentTimeMillis()

        return database.withTransaction {
            val savedId = if (recordId == null || recordId == 0L) {
                recordDao.insert(
                    RecordEntity(
                        categoryId = categoryId,
                        title = trimmedTitle,
                        description = description.trim(),
                        eventDate = eventDate,
                        monetaryAmount = monetaryAmount,
                        isFavorite = isFavorite,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val existing = recordDao.getById(recordId)
                    ?: throw IllegalArgumentException("رکورد یافت نشد")
                recordDao.update(
                    existing.copy(
                        categoryId = categoryId,
                        title = trimmedTitle,
                        description = description.trim(),
                        eventDate = eventDate,
                        monetaryAmount = monetaryAmount,
                        isFavorite = isFavorite,
                        updatedAt = now
                    )
                )
                recordId
            }

            // Upsert custom field values without wiping historical orphan values from old categories
            val existingValues = customFieldDao.getValuesForRecordSync(savedId).associateBy { it.fieldDefinitionId }
            customFieldValues.forEach { (defId, valueStr) ->
                val prev = existingValues[defId]
                customFieldDao.upsertValue(
                    CustomFieldValueEntity(
                        id = prev?.id ?: 0L,
                        recordId = savedId,
                        fieldDefinitionId = defId,
                        value = valueStr,
                        updatedAt = now
                    )
                )
            }

            tagDao.clearTagsForRecord(savedId)
            tagIds.forEach { tagId ->
                tagDao.attachTag(RecordTagCrossRef(recordId = savedId, tagId = tagId))
            }

            savedId
        }
    }

    suspend fun duplicateRecord(recordId: Long): Long {
        val original = recordDao.getById(recordId) ?: throw IllegalArgumentException("رکورد یافت نشد")
        val now = System.currentTimeMillis()
        val values = customFieldDao.getValuesForRecordSync(recordId)
        val tagIds = tagDao.getTagIdsForRecordSync(recordId)
        val attachments = attachmentDao.getForRecordSync(recordId)

        return database.withTransaction {
            val newId = recordDao.insert(
                original.copy(
                    id = 0L,
                    title = "${original.title} (کپی)",
                    createdAt = now,
                    updatedAt = now
                )
            )
            values.forEach { v ->
                customFieldDao.upsertValue(
                    CustomFieldValueEntity(
                        id = 0L,
                        recordId = newId,
                        fieldDefinitionId = v.fieldDefinitionId,
                        value = v.value,
                        updatedAt = now
                    )
                )
            }
            tagIds.forEach { tid ->
                tagDao.attachTag(RecordTagCrossRef(newId, tid))
            }
            attachments.forEach { att ->
                attachmentDao.insert(
                    att.copy(
                        id = 0L,
                        recordId = newId,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            newId
        }
    }

    suspend fun moveRecord(recordId: Long, newCategoryId: Long?) {
        recordDao.moveRecord(recordId, newCategoryId, System.currentTimeMillis())
    }

    suspend fun setRecordFavorite(recordId: Long, favorite: Boolean) {
        recordDao.setFavorite(recordId, favorite, System.currentTimeMillis())
    }

    suspend fun setRecordArchived(recordId: Long, archived: Boolean) {
        recordDao.setArchived(recordId, archived, System.currentTimeMillis())
    }

    suspend fun softDeleteRecord(recordId: Long) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            recordDao.softDelete(recordId, now)
            attachmentDao.setDeletedForRecord(recordId, true, now)
        }
    }

    suspend fun restoreRecordFromTrash(recordId: Long) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            recordDao.restoreFromTrash(recordId, now)
            attachmentDao.setDeletedForRecord(recordId, false, now)
        }
    }

    suspend fun deleteRecordPermanently(recordId: Long) {
        val attachments = attachmentDao.getAllSync().filter { it.recordId == recordId }
        database.withTransaction {
            attachments.forEach { att ->
                val refs = attachmentDao.countByPathExcluding(att.storedRelativePath, att.id)
                attachmentDao.deleteById(att.id)
                if (refs == 0) {
                    storageManager.deleteStoredFiles(att.storedRelativePath, att.thumbnailRelativePath)
                }
            }
            recordDao.deletePermanently(recordId)
        }
    }

    suspend fun emptyTrash() {
        val trashedRecs = recordDao.getAllSync().filter { it.isDeleted }
        trashedRecs.forEach { deleteRecordPermanently(it.id) }
        financeDao.emptyTrash()
    }

    // Record Links (Many-to-Many)
    fun observeLinkedRecords(recordId: Long): Flow<List<RecordEntity>> =
        recordDao.observeLinkedRecords(recordId)

    suspend fun linkRecords(recordA: Long, recordB: Long, note: String = "") {
        if (recordA == recordB) return
        val first = minOf(recordA, recordB)
        val second = maxOf(recordA, recordB)
        recordDao.insertLink(
            RecordLinkEntity(
                sourceRecordId = first,
                targetRecordId = second,
                note = note.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun unlinkRecords(recordA: Long, recordB: Long) {
        recordDao.removeLinkBetween(recordA, recordB)
    }

    // Attachments
    fun observeAttachmentsForRecord(recordId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.observeForRecord(recordId)

    fun observeAttachmentsForTransaction(transactionId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.observeForTransaction(transactionId)

    suspend fun addAttachmentFromUri(
        recordId: Long? = null,
        transactionId: Long? = null,
        uri: Uri,
        forcedType: AttachmentType? = null,
        caption: String = ""
    ): Long {
        val stored = storageManager.importUri(uri, forcedType)
        val now = System.currentTimeMillis()
        return attachmentDao.insert(
            AttachmentEntity(
                recordId = recordId,
                transactionId = transactionId,
                fileName = stored.fileName,
                storedRelativePath = stored.storedRelativePath,
                thumbnailRelativePath = stored.thumbnailRelativePath,
                mimeType = stored.mimeType,
                attachmentType = stored.attachmentType.name,
                fileSizeBytes = stored.fileSizeBytes,
                caption = caption.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun addAttachmentFromFile(
        recordId: Long? = null,
        transactionId: Long? = null,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        caption: String = ""
    ): Long {
        val stored = storageManager.importLocalFile(sourceFile, displayName, mimeType)
        val now = System.currentTimeMillis()
        return attachmentDao.insert(
            AttachmentEntity(
                recordId = recordId,
                transactionId = transactionId,
                fileName = stored.fileName,
                storedRelativePath = stored.storedRelativePath,
                thumbnailRelativePath = stored.thumbnailRelativePath,
                mimeType = stored.mimeType,
                attachmentType = stored.attachmentType.name,
                fileSizeBytes = stored.fileSizeBytes,
                caption = caption.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun renameAttachment(attachmentId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            attachmentDao.rename(attachmentId, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun updateAttachmentCaption(attachmentId: Long, caption: String) {
        attachmentDao.updateCaption(attachmentId, caption.trim(), System.currentTimeMillis())
    }

    suspend fun deleteAttachmentSafely(attachmentId: Long) {
        val att = attachmentDao.getById(attachmentId) ?: return
        val otherRefs = attachmentDao.countByPathExcluding(att.storedRelativePath, att.id)
        attachmentDao.deleteById(attachmentId)
        if (otherRefs == 0) {
            storageManager.deleteStoredFiles(att.storedRelativePath, att.thumbnailRelativePath)
        }
    }

    // Tags
    fun observeTagsForRecord(recordId: Long): Flow<List<TagEntity>> =
        tagDao.observeTagsForRecord(recordId)

    suspend fun createTag(name: String, colorHex: Long = 0xFF263D58L): Result<Long> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "نام برچسب نمی‌تواند خالی باشد" }
        tagDao.insert(TagEntity(name = trimmed, colorHex = colorHex))
    }

    suspend fun updateTag(tag: TagEntity) {
        val trimmed = tag.name.trim()
        if (trimmed.isNotEmpty()) {
            tagDao.update(tag.copy(name = trimmed))
        }
    }

    suspend fun deleteTag(tagId: Long) {
        tagDao.deleteById(tagId)
    }

    // Financial Transactions
    fun observeTransaction(id: Long): Flow<FinancialTransactionEntity?> = financeDao.observeById(id)

    fun observeLinkedRecordsForTransaction(transactionId: Long): Flow<List<RecordEntity>> =
        financeDao.observeLinkedRecordsForTransaction(transactionId)

    fun observeTransactionsForRecord(recordId: Long): Flow<List<FinancialTransactionEntity>> =
        financeDao.observeTransactionsForRecord(recordId)

    suspend fun saveTransaction(
        transactionId: Long?,
        title: String,
        description: String,
        amount: Long,
        type: TransactionType,
        transactionDate: Long,
        financialCategory: String,
        paymentMethod: String,
        linkedRecordIds: Set<Long>
    ): Long {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "عنوان تراکنش الزامی است" }
        require(amount > 0L) { "مبلغ باید بزرگ‌تر از صفر باشد" }
        val now = System.currentTimeMillis()

        return database.withTransaction {
            val savedId = if (transactionId == null || transactionId == 0L) {
                financeDao.insert(
                    FinancialTransactionEntity(
                        title = trimmedTitle,
                        description = description.trim(),
                        amount = amount,
                        type = type.name,
                        transactionDate = transactionDate,
                        financialCategory = financialCategory.trim().ifBlank { "سایر" },
                        paymentMethod = paymentMethod.trim().ifBlank { "نقد" },
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val existing = financeDao.getById(transactionId)
                    ?: throw IllegalArgumentException("تراکنش یافت نشد")
                financeDao.update(
                    existing.copy(
                        title = trimmedTitle,
                        description = description.trim(),
                        amount = amount,
                        type = type.name,
                        transactionDate = transactionDate,
                        financialCategory = financialCategory.trim().ifBlank { "سایر" },
                        paymentMethod = paymentMethod.trim().ifBlank { "نقد" },
                        updatedAt = now
                    )
                )
                transactionId
            }

            financeDao.clearLinksForTransaction(savedId)
            linkedRecordIds.forEach { recId ->
                financeDao.insertTransactionRecordLink(
                    TransactionRecordLinkEntity(transactionId = savedId, recordId = recId)
                )
            }
            savedId
        }
    }

    suspend fun softDeleteTransaction(transactionId: Long) {
        financeDao.softDelete(transactionId, System.currentTimeMillis())
    }

    suspend fun restoreTransactionFromTrash(transactionId: Long) {
        financeDao.restoreFromTrash(transactionId, System.currentTimeMillis())
    }

    suspend fun deleteTransactionPermanently(transactionId: Long) {
        val attachments = attachmentDao.getAllSync().filter { it.transactionId == transactionId }
        database.withTransaction {
            attachments.forEach { att ->
                val refs = attachmentDao.countByPathExcluding(att.storedRelativePath, att.id)
                attachmentDao.deleteById(att.id)
                if (refs == 0) {
                    storageManager.deleteStoredFiles(att.storedRelativePath, att.thumbnailRelativePath)
                }
            }
            financeDao.deletePermanently(transactionId)
        }
    }

    // Global Search
    suspend fun saveRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            searchDao.saveRecentSearch(RecentSearchEntity(query = trimmed, searchedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteRecentSearch(query: String) {
        searchDao.deleteRecentSearch(query)
    }

    suspend fun clearRecentSearches() {
        searchDao.clearRecentSearches()
    }

    suspend fun searchGlobal(filter: SearchFilter): List<SearchResultItem> {
        val query = filter.query.trim()
        val categoriesMap = categoryDao.getAllSync().associateBy { it.id }
        val results = ArrayList<SearchResultItem>()

        if (filter.includeRecords) {
            val allowedCategoryIds = filter.categoryId?.let { getDescendantCategoryIds(it).toSet() }
            val taggedRecordIds = filter.tagId?.let { tId ->
                tagDao.getAllRecordTagsSync().filter { it.tagId == tId }.map { it.recordId }.toSet()
            }
            val allValues = customFieldDao.getAllValuesSync().groupBy { it.recordId }
            val allRecordTags = tagDao.getAllRecordTagsSync().groupBy { it.recordId }
            val tagsMap = tagDao.getAllSync().associateBy { it.id }

            val candidateRecords = searchDao.searchRecords(query, filter.includeArchived)
            for (rec in candidateRecords) {
                if (allowedCategoryIds != null && rec.categoryId !in allowedCategoryIds) continue
                if (taggedRecordIds != null && rec.id !in taggedRecordIds) continue
                if (filter.dateFromMillis != null && rec.createdAt < filter.dateFromMillis) continue
                if (filter.dateToMillis != null && rec.createdAt > filter.dateToMillis) continue
                if (filter.minAmount != null && (rec.monetaryAmount == null || rec.monetaryAmount < filter.minAmount)) continue
                if (filter.maxAmount != null && (rec.monetaryAmount == null || rec.monetaryAmount > filter.maxAmount)) continue

                val catName = rec.categoryId?.let { categoriesMap[it]?.name } ?: "بدون دسته‌بندی"
                val matchedIn = when {
                    query.isBlank() -> "فیلتر"
                    rec.title.contains(query, ignoreCase = true) -> "عنوان"
                    rec.description.contains(query, ignoreCase = true) -> "توضیحات"
                    catName.contains(query, ignoreCase = true) -> "دسته‌بندی"
                    allRecordTags[rec.id].orEmpty().any { tagsMap[it.tagId]?.name?.contains(query, ignoreCase = true) == true } -> "برچسب"
                    allValues[rec.id].orEmpty().any { it.value.contains(query, ignoreCase = true) } -> "فیلد سفارشی"
                    else -> "رکورد"
                }

                results.add(
                    SearchResultItem.RecordMatch(
                        recordId = rec.id,
                        title = rec.title,
                        subtitle = rec.description.ifBlank { catName },
                        categoryName = catName,
                        monetaryAmount = rec.monetaryAmount,
                        updatedAt = rec.updatedAt,
                        matchedIn = matchedIn
                    )
                )
            }
        }

        if (filter.includeTransactions && filter.categoryId == null && filter.tagId == null) {
            val transactions = financeDao.getAllSync().filter { !it.isDeleted }
            for (tx in transactions) {
                val matchesQuery = query.isBlank() ||
                    tx.title.contains(query, ignoreCase = true) ||
                    tx.description.contains(query, ignoreCase = true) ||
                    tx.financialCategory.contains(query, ignoreCase = true) ||
                    tx.paymentMethod.contains(query, ignoreCase = true)
                if (!matchesQuery) continue
                if (filter.dateFromMillis != null && tx.transactionDate < filter.dateFromMillis) continue
                if (filter.dateToMillis != null && tx.transactionDate > filter.dateToMillis) continue
                if (filter.minAmount != null && tx.amount < filter.minAmount) continue
                if (filter.maxAmount != null && tx.amount > filter.maxAmount) continue

                results.add(
                    SearchResultItem.TransactionMatch(
                        transactionId = tx.id,
                        title = tx.title,
                        subtitle = tx.description.ifBlank { tx.financialCategory },
                        amount = tx.amount,
                        type = TransactionType.fromString(tx.type),
                        financialCategory = tx.financialCategory,
                        transactionDate = tx.transactionDate
                    )
                )
            }
        }

        return results
    }
}
