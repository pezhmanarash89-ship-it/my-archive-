package com.example.ui.screens.record

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RecordCard
import com.example.ui.viewmodel.ArchiveViewModel
import kotlinx.coroutines.flow.flowOf

@Composable
fun RecordListScreen(
    categoryId: Long?,
    mode: String,
    tagId: Long?,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onCreateRecord: (Long?) -> Unit
) {
    val allCategories by viewModel.allActiveCategories.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val recordsFlow = remember(categoryId, mode, tagId) {
        when {
            tagId != null -> viewModel.repository.allActiveRecords // filtered below or via tag DAO
            mode == "archived" -> viewModel.archivedRecords
            mode == "uncategorized" -> viewModel.observeUncategorizedRecords()
            categoryId != null -> viewModel.observeRecordsInCategoryTree(categoryId)
            else -> viewModel.allActiveRecords
        }
    }

    val tagRecords by remember(tagId) {
        if (tagId != null) viewModel.repository.let {
            // Observe via TagDao through repository
            flowOf(emptyList<com.example.data.local.entity.RecordEntity>())
        } else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val baseRecords by recordsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val taggedFlow = remember(tagId) {
        if (tagId != null) {
            kotlinx.coroutines.flow.flow {
                emit(viewModel.repository.searchGlobal(com.example.domain.model.SearchFilter(tagId = tagId, includeTransactions = false)))
            }
        } else flowOf(emptyList())
    }
    val taggedSearchResults by taggedFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val records = remember(baseRecords, tagId, taggedSearchResults, mode) {
        when {
            tagId != null -> {
                val ids = taggedSearchResults.mapNotNull {
                    (it as? com.example.domain.model.SearchResultItem.RecordMatch)?.recordId
                }.toSet()
                baseRecords.filter { it.id in ids }
            }
            mode == "favorites" -> baseRecords.filter { it.isFavorite }
            else -> baseRecords
        }
    }

    val categoryNameMap = remember(allCategories) { allCategories.associate { it.id to it.name } }
    val title = when {
        tagId != null -> "رکوردهای برچسب «${allTags.firstOrNull { it.id == tagId }?.name ?: ""}»"
        mode == "archived" -> "رکوردهای بایگانی‌شده"
        mode == "uncategorized" -> "رکوردهای بدون دسته‌بندی"
        mode == "favorites" -> "رکوردهای برگزیده"
        categoryId != null -> categoryNameMap[categoryId] ?: "لیست رکوردها"
        else -> "همه رکوردها"
    }

    Scaffold(
        topBar = { ArchiveTopBar(title = title, onBack = onBack) },
        floatingActionButton = {
            if (mode != "archived") {
                FloatingActionButton(
                    onClick = { onCreateRecord(categoryId) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = "ثبت رکورد جدید")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            if (records.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Description,
                    title = "رکوردی یافت نشد",
                    subtitle = "در این بخش هنوز رکوردی ثبت نشده است.",
                    actionLabel = if (mode != "archived") "ثبت رکورد جدید" else null,
                    onAction = if (mode != "archived") ({ onCreateRecord(categoryId) }) else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(records, key = { it.id }) { rec ->
                        RecordCard(
                            record = rec,
                            categoryName = rec.categoryId?.let { categoryNameMap[it] } ?: "بدون دسته‌بندی",
                            prefs = prefs,
                            onClick = { onOpenRecord(rec.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}
