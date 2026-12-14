package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MyArchiveApp
import com.example.data.backup.BackupManager
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.data.local.entity.CustomFieldValueEntity
import com.example.data.local.entity.FinancialTransactionEntity
import com.example.data.local.entity.RecentSearchEntity
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.TagEntity
import com.example.domain.model.AppPreferences
import com.example.domain.model.AttachmentType
import com.example.domain.model.BackupSummary
import com.example.domain.model.CategoryBreadcrumb
import com.example.domain.model.CategoryDeleteAction
import com.example.domain.model.CurrencyUnit
import com.example.domain.model.CustomFieldType
import com.example.domain.model.DashboardStats
import com.example.domain.model.NumeralMode
import com.example.domain.model.PersianDateFormat
import com.example.domain.model.SearchFilter
import com.example.domain.model.SearchResultItem
import com.example.domain.model.TransactionType
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MyArchiveApp
    val repository = app.repository
    val storageManager = app.storageManager
    val preferencesManager = app.preferencesManager
    val backupManager = app.backupManager

    val preferences: StateFlow<AppPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = preferencesManager.preferencesFlow.first()
            if (!initial.isPinEnabled) {
                _isUnlocked.value = true
            }
        }
    }

    fun unlockApp() {
        _isUnlocked.value = true
    }

    val dashboardStats: StateFlow<DashboardStats> = repository.dashboardStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val categories: StateFlow<List<CategoryEntity>> = repository.nonArchivedCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allActiveCategories: StateFlow<List<CategoryEntity>> = repository.allActiveCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteCategories: StateFlow<List<CategoryEntity>> = repository.favoriteCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedCategories: StateFlow<List<CategoryEntity>> = repository.archivedCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentCreatedRecords: StateFlow<List<RecordEntity>> = repository.recentCreatedRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyModifiedRecords: StateFlow<List<RecordEntity>> = repository.recentlyModifiedRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allActiveRecords: StateFlow<List<RecordEntity>> = repository.allActiveRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedRecords: StateFlow<List<RecordEntity>> = repository.archivedRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedRecords: StateFlow<List<RecordEntity>> = repository.trashedRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allActiveAttachments: StateFlow<List<AttachmentEntity>> = repository.allActiveAttachments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<FinancialTransactionEntity>> = repository.allActiveTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedTransactions: StateFlow<List<FinancialTransactionEntity>> = repository.trashedTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalIncome: StateFlow<Long> = repository.totalIncome
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalExpense: StateFlow<Long> = repository.totalExpense
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val allTags: StateFlow<List<TagEntity>> = repository.allTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<RecentSearchEntity>> = repository.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search State
    private val _searchFilter = MutableStateFlow(SearchFilter())
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val searchResults: StateFlow<List<SearchResultItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    fun updateSearchFilter(transform: (SearchFilter) -> SearchFilter) {
        _searchFilter.value = transform(_searchFilter.value)
    }

    fun executeSearch(saveHistory: Boolean = true) {
        val current = _searchFilter.value
        viewModelScope.launch {
            _isSearching.value = true
            if (saveHistory && current.query.isNotBlank()) {
                repository.saveRecentSearch(current.query)
            }
            _searchResults.value = repository.searchGlobal(current)
            _isSearching.value = false
        }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch { repository.deleteRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    // Category flows & actions
    fun observeCategory(id: Long): Flow<CategoryEntity?> = repository.observeCategory(id)
    fun observeRecordsInCategoryTree(categoryId: Long): Flow<List<RecordEntity>> =
        repository.observeRecordsInCategoryTree(categoryId)
    fun observeUncategorizedRecords(): Flow<List<RecordEntity>> =
        repository.observeUncategorizedRecords()
    fun observeCustomFieldsForCategory(categoryId: Long): Flow<List<CustomFieldDefinitionEntity>> =
        repository.observeCustomFieldsForCategory(categoryId)

    suspend fun getBreadcrumbs(categoryId: Long?): List<CategoryBreadcrumb> =
        repository.getBreadcrumbs(categoryId)

    suspend fun getDescendantIds(categoryId: Long): List<Long> =
        repository.getDescendantCategoryIds(categoryId)

    suspend fun getEffectiveCustomFields(categoryId: Long?): List<CustomFieldDefinitionEntity> =
        repository.getEffectiveCustomFieldsForCategory(categoryId)

    fun createCategory(
        name: String,
        parentId: Long?,
        description: String,
        iconName: String,
        colorHex: Long,
        isFavorite: Boolean,
        onDone: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.createCategory(name, parentId, description, iconName, colorHex, isFavorite)
            onDone(id)
        }
    }

    fun updateCategory(
        id: Long,
        name: String,
        newParentId: Long?,
        description: String,
        iconName: String,
        colorHex: Long,
        isFavorite: Boolean,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateCategory(id, name, newParentId, description, iconName, colorHex, isFavorite)
            onResult(res)
        }
    }

    fun moveCategory(categoryId: Long, newParentId: Long?, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.moveCategory(categoryId, newParentId))
        }
    }

    fun swapCategoryOrder(firstId: Long, secondId: Long) {
        viewModelScope.launch { repository.swapCategoryOrder(firstId, secondId) }
    }

    fun setCategoryArchived(categoryId: Long, archived: Boolean) {
        viewModelScope.launch { repository.setCategoryArchived(categoryId, archived) }
    }

    fun deleteCategorySafely(categoryId: Long, action: CategoryDeleteAction, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCategorySafely(categoryId, action)
            onDone()
        }
    }

    // Custom Fields
    fun saveCustomField(
        id: Long?,
        categoryId: Long,
        name: String,
        fieldType: CustomFieldType,
        options: List<String>,
        defaultValue: String,
        isRequired: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveCustomFieldDefinition(id, categoryId, name, fieldType, options, defaultValue, isRequired)
            onDone()
        }
    }

    fun reorderCustomFields(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderCustomFields(orderedIds) }
    }

    fun deleteCustomField(id: Long) {
        viewModelScope.launch { repository.deleteCustomFieldDefinition(id) }
    }

    // Record flows & actions
    fun observeRecord(recordId: Long): Flow<RecordEntity?> = repository.observeRecord(recordId)
    fun observeFieldValues(recordId: Long): Flow<List<CustomFieldValueEntity>> =
        repository.observeFieldValuesForRecord(recordId)
    fun observeAttachmentsForRecord(recordId: Long): Flow<List<AttachmentEntity>> =
        repository.observeAttachmentsForRecord(recordId)
    fun observeTagsForRecord(recordId: Long): Flow<List<TagEntity>> =
        repository.observeTagsForRecord(recordId)
    fun observeLinkedRecords(recordId: Long): Flow<List<RecordEntity>> =
        repository.observeLinkedRecords(recordId)
    fun observeTransactionsForRecord(recordId: Long): Flow<List<FinancialTransactionEntity>> =
        repository.observeTransactionsForRecord(recordId)

    fun saveRecord(
        recordId: Long?,
        categoryId: Long?,
        title: String,
        description: String,
        eventDate: Long?,
        monetaryAmount: Long?,
        isFavorite: Boolean,
        customFieldValues: Map<Long, String>,
        tagIds: Set<Long>,
        pendingAttachments: List<com.example.ui.components.PendingAttachment> = emptyList(),
        onDone: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val savedId = repository.saveRecord(
                recordId, categoryId, title, description, eventDate, monetaryAmount, isFavorite, customFieldValues, tagIds
            )
            pendingAttachments.forEach { pending ->
                when (pending) {
                    is com.example.ui.components.PendingAttachment.FromUri -> {
                        repository.addAttachmentFromUri(recordId = savedId, uri = pending.uri, forcedType = pending.forcedType)
                    }
                    is com.example.ui.components.PendingAttachment.FromCameraFile -> {
                        if (pending.file.exists()) {
                            repository.addAttachmentFromFile(
                                recordId = savedId,
                                sourceFile = pending.file,
                                displayName = pending.displayName,
                                mimeType = "image/jpeg"
                            )
                        }
                    }
                }
            }
            onDone(savedId)
        }
    }

    fun duplicateRecord(recordId: Long, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val copyId = repository.duplicateRecord(recordId)
            onDone(copyId)
        }
    }

    fun moveRecord(recordId: Long, newCategoryId: Long?) {
        viewModelScope.launch { repository.moveRecord(recordId, newCategoryId) }
    }

    fun setRecordFavorite(recordId: Long, favorite: Boolean) {
        viewModelScope.launch { repository.setRecordFavorite(recordId, favorite) }
    }

    fun setRecordArchived(recordId: Long, archived: Boolean) {
        viewModelScope.launch { repository.setRecordArchived(recordId, archived) }
    }

    fun softDeleteRecord(recordId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.softDeleteRecord(recordId)
            onDone()
        }
    }

    fun restoreRecordFromTrash(recordId: Long) {
        viewModelScope.launch { repository.restoreRecordFromTrash(recordId) }
    }

    fun deleteRecordPermanently(recordId: Long) {
        viewModelScope.launch { repository.deleteRecordPermanently(recordId) }
    }

    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }

    fun linkRecords(recordA: Long, recordB: Long) {
        viewModelScope.launch { repository.linkRecords(recordA, recordB) }
    }

    fun unlinkRecords(recordA: Long, recordB: Long) {
        viewModelScope.launch { repository.unlinkRecords(recordA, recordB) }
    }

    // Attachments
    fun observeAttachmentsForTransaction(transactionId: Long): Flow<List<AttachmentEntity>> =
        repository.observeAttachmentsForTransaction(transactionId)

    fun addAttachmentFromUri(
        recordId: Long? = null,
        transactionId: Long? = null,
        uri: Uri,
        forcedType: AttachmentType? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addAttachmentFromUri(recordId, transactionId, uri, forcedType)
            onDone()
        }
    }

    fun addAttachmentFromFile(
        recordId: Long? = null,
        transactionId: Long? = null,
        file: File,
        displayName: String,
        mimeType: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addAttachmentFromFile(recordId, transactionId, file, displayName, mimeType)
            onDone()
        }
    }

    fun renameAttachment(attachmentId: Long, newName: String) {
        viewModelScope.launch { repository.renameAttachment(attachmentId, newName) }
    }

    fun updateAttachmentCaption(attachmentId: Long, caption: String) {
        viewModelScope.launch { repository.updateAttachmentCaption(attachmentId, caption) }
    }

    fun deleteAttachment(attachmentId: Long) {
        viewModelScope.launch { repository.deleteAttachmentSafely(attachmentId) }
    }

    // Finance
    fun observeTransaction(id: Long): Flow<FinancialTransactionEntity?> =
        repository.observeTransaction(id)
    fun observeLinkedRecordsForTransaction(transactionId: Long): Flow<List<RecordEntity>> =
        repository.observeLinkedRecordsForTransaction(transactionId)

    fun saveTransaction(
        transactionId: Long?,
        title: String,
        description: String,
        amount: Long,
        type: TransactionType,
        transactionDate: Long,
        financialCategory: String,
        paymentMethod: String,
        linkedRecordIds: Set<Long>,
        pendingAttachments: List<com.example.ui.components.PendingAttachment> = emptyList(),
        onDone: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val savedId = repository.saveTransaction(
                transactionId, title, description, amount, type, transactionDate, financialCategory, paymentMethod, linkedRecordIds
            )
            pendingAttachments.forEach { pending ->
                when (pending) {
                    is com.example.ui.components.PendingAttachment.FromUri -> {
                        repository.addAttachmentFromUri(transactionId = savedId, uri = pending.uri, forcedType = pending.forcedType)
                    }
                    is com.example.ui.components.PendingAttachment.FromCameraFile -> {
                        if (pending.file.exists()) {
                            repository.addAttachmentFromFile(
                                transactionId = savedId,
                                sourceFile = pending.file,
                                displayName = pending.displayName,
                                mimeType = "image/jpeg"
                            )
                        }
                    }
                }
            }
            onDone(savedId)
        }
    }

    fun softDeleteTransaction(transactionId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.softDeleteTransaction(transactionId)
            onDone()
        }
    }

    fun restoreTransactionFromTrash(transactionId: Long) {
        viewModelScope.launch { repository.restoreTransactionFromTrash(transactionId) }
    }

    fun deleteTransactionPermanently(transactionId: Long) {
        viewModelScope.launch { repository.deleteTransactionPermanently(transactionId) }
    }

    // Tags
    fun createTag(name: String, colorHex: Long, onResult: (Result<Long>) -> Unit = {}) {
        viewModelScope.launch {
            onResult(repository.createTag(name, colorHex))
        }
    }

    fun updateTag(tag: TagEntity) {
        viewModelScope.launch { repository.updateTag(tag) }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch { repository.deleteTag(tagId) }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setDateFormat(format: PersianDateFormat) {
        viewModelScope.launch { preferencesManager.setDateFormat(format) }
    }

    fun setNumeralMode(mode: NumeralMode) {
        viewModelScope.launch { preferencesManager.setNumeralMode(mode) }
    }

    fun setCurrency(unit: CurrencyUnit, customLabel: String = "") {
        viewModelScope.launch { preferencesManager.setCurrency(unit, customLabel) }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            preferencesManager.setPin(pin)
            _isUnlocked.value = true
        }
    }

    fun disablePin() {
        viewModelScope.launch { preferencesManager.disablePin() }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setBiometricEnabled(enabled) }
    }

    // Backup & Restore
    private val _backupProgress = MutableStateFlow(0f)
    val backupProgress: StateFlow<Float> = _backupProgress.asStateFlow()

    private val _backupMessage = MutableStateFlow("")
    val backupMessage: StateFlow<String> = _backupMessage.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _lastBackupSummary = MutableStateFlow<BackupSummary?>(null)
    val lastBackupSummary: StateFlow<BackupSummary?> = _lastBackupSummary.asStateFlow()

    fun createBackupToUri(uri: Uri, password: String?, onResult: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = 0f
            _backupMessage.value = "آماده‌سازی پشتیبان..."
            val result = runCatching {
                backupManager.createBackupToUri(uri, password) { prog, msg ->
                    _backupProgress.value = prog
                    _backupMessage.value = msg
                }
            }
            result.getOrNull()?.let { _lastBackupSummary.value = it }
            _isBackupBusy.value = false
            onResult(result)
        }
    }

    fun inspectBackupUri(uri: Uri, password: String?, onResult: (BackupManager.InspectResult) -> Unit) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val res = backupManager.inspectBackupUri(uri, password)
            _isBackupBusy.value = false
            onResult(res)
        }
    }

    fun restoreBackupFromUri(uri: Uri, password: String?, onResult: (BackupManager.RestoreResult) -> Unit) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = 0f
            _backupMessage.value = "شروع بازیابی..."
            val res = backupManager.restoreBackupFromUri(uri, password) { prog, msg ->
                _backupProgress.value = prog
                _backupMessage.value = msg
            }
            _isBackupBusy.value = false
            onResult(res)
        }
    }
}
