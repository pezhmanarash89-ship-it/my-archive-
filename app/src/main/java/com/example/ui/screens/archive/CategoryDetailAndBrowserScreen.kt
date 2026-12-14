package com.example.ui.screens.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CategoryBreadcrumb
import com.example.domain.model.CategoryDeleteAction
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CategoryPickerDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RecordCard
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.PersianFormatter
import kotlinx.coroutines.launch

@Composable
fun CategoryDetailScreen(
    categoryId: Long,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenCategory: (Long) -> Unit,
    onCreateSubcategory: (Long) -> Unit,
    onEditCategory: (Long) -> Unit,
    onOpenCustomFields: (Long) -> Unit,
    onCreateRecord: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit
) {
    val category by viewModel.observeCategory(categoryId).collectAsStateWithLifecycle(initialValue = null)
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val treeRecords by viewModel.observeRecordsInCategoryTree(categoryId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var breadcrumbs by remember { mutableStateOf<List<CategoryBreadcrumb>>(emptyList()) }
    var showDescendants by remember { mutableStateOf(true) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var excludedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(categoryId, allCategories) {
        breadcrumbs = viewModel.getBreadcrumbs(categoryId)
        excludedIds = viewModel.getDescendantIds(categoryId).toSet()
    }

    val subcategories = remember(allCategories, categoryId) {
        allCategories.filter { it.parentId == categoryId }
    }
    val categoryNames = remember(allCategories) { allCategories.associate { it.id to it.name } }
    val displayedRecords = remember(treeRecords, showDescendants, categoryId) {
        if (showDescendants) treeRecords else treeRecords.filter { it.categoryId == categoryId }
    }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = category?.name ?: "جزئیات دسته‌بندی",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { onOpenCustomFields(categoryId) }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "فیلدهای سفارشی")
                    }
                    IconButton(onClick = { onEditCategory(categoryId) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش دسته‌بندی")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onCreateRecord(categoryId) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_record_in_category")
            ) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = "ثبت رکورد جدید")
            }
        }
    ) { padding ->
        val currentCat = category
        if (currentCat == null) {
            EmptyStateView(
                icon = Icons.Rounded.Archive,
                title = "دسته‌بندی یافت نشد",
                subtitle = "ممکن است این دسته‌بندی حذف یا جابه‌جا شده باشد.",
                modifier = Modifier.padding(padding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Breadcrumbs
            if (breadcrumbs.isNotEmpty()) {
                item {
                    LazyRow(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(breadcrumbs) { idx, crumb ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (crumb.id == categoryId) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = crumb.id != categoryId) { onOpenCategory(crumb.id) }
                            ) {
                                Text(
                                    text = crumb.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (crumb.id == categoryId) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (idx < breadcrumbs.lastIndex) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Category Hero & Action Bar
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIconBadge(currentCat.iconName, currentCat.colorHex, sizeDp = 52)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentCat.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentCat.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = currentCat.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onCreateSubcategory(categoryId) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("زیردسته", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenCustomFields(categoryId) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("فیلدها", maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showMoveDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("انتقال", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حذف / بایگانی", color = MaterialTheme.colorScheme.error, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Subcategories section
            if (subcategories.isNotEmpty()) {
                item {
                    Text(
                        text = "زیردسته‌ها (${PersianFormatter.formatInt(subcategories.size, prefs.numeralMode)})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                itemsIndexed(subcategories, key = { _, sub -> "sub_${sub.id}" }) { idx, sub ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenCategory(sub.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(sub.iconName, sub.colorHex, sizeDp = 40)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = sub.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (idx > 0) {
                                IconButton(onClick = { viewModel.swapCategoryOrder(sub.id, subcategories[idx - 1].id) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا")
                                }
                            }
                            if (idx < subcategories.lastIndex) {
                                IconButton(onClick = { viewModel.swapCategoryOrder(sub.id, subcategories[idx + 1].id) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین")
                                }
                            }
                        }
                    }
                }
            }

            // Records filter toggle (Direct vs Including all nested descendants)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "رکوردها (${PersianFormatter.formatInt(displayedRecords.size, prefs.numeralMode)})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = showDescendants,
                            onClick = { showDescendants = true },
                            label = { Text("با زیرمجموعه") }
                        )
                        FilterChip(
                            selected = !showDescendants,
                            onClick = { showDescendants = false },
                            label = { Text("فقط مستقیم") }
                        )
                    }
                }
            }

            if (displayedRecords.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.NoteAdd,
                        title = "رکوردی در این دسته‌بندی نیست",
                        subtitle = "می‌توانید رکورد جدیدی در این دسته‌بندی ثبت کنید یا زیردسته بسازید.",
                        actionLabel = "ثبت رکورد جدید",
                        onAction = { onCreateRecord(categoryId) }
                    )
                }
            } else {
                items(displayedRecords, key = { "rec_${it.id}" }) { record ->
                    RecordCard(
                        record = record,
                        categoryName = record.categoryId?.let { categoryNames[it] } ?: currentCat.name,
                        prefs = prefs,
                        onClick = { onOpenRecord(record.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showMoveDialog) {
        CategoryPickerDialog(
            title = "انتقال دسته‌بندی به...",
            categories = allCategories,
            selectedCategoryId = category?.parentId,
            allowRootOption = true,
            rootLabel = "سطح اصلی (ریشه)",
            excludedCategoryIds = excludedIds,
            onSelect = { targetParentId ->
                showMoveDialog = false
                viewModel.moveCategory(categoryId, targetParentId) { res ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (res.isSuccess) "دسته‌بندی با موفقیت جابه‌جا شد"
                            else res.exceptionOrNull()?.message ?: "خطا در جابه‌جایی"
                        )
                    }
                }
            },
            onDismiss = { showMoveDialog = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("مدیریت حذف دسته‌بندی") },
            text = {
                Text(
                    "برای جلوگیری از حذف ناخواسته رکوردها و زیردسته‌ها، یکی از گزینه‌های ایمن زیر را انتخاب کنید:"
                )
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCategorySafely(categoryId, CategoryDeleteAction.ARCHIVE_INSTEAD) {
                            onBack()
                        }
                    }) {
                        Text("بایگانی دسته‌بندی (پیشنهادی)")
                    }
                    TextButton(onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCategorySafely(categoryId, CategoryDeleteAction.MOVE_TO_PARENT) {
                            onBack()
                        }
                    }) {
                        Text("حذف و انتقال رکوردها به دسته والد")
                    }
                    TextButton(onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCategorySafely(categoryId, CategoryDeleteAction.MOVE_TO_ROOT) {
                            onBack()
                        }
                    }) {
                        Text("حذف و انتقال رکوردها به ریشه", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun NestedCategoryBrowserScreen(
    initialParentId: Long?,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenCategory: (Long) -> Unit,
    onCreateCategory: (Long?) -> Unit
) {
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val allRecords by viewModel.allActiveRecords.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var currentParentId by remember(initialParentId) { mutableStateOf(initialParentId) }
    var breadcrumbs by remember { mutableStateOf<List<CategoryBreadcrumb>>(emptyList()) }

    LaunchedEffect(currentParentId, allCategories) {
        breadcrumbs = viewModel.getBreadcrumbs(currentParentId)
    }

    val children = remember(allCategories, currentParentId) {
        allCategories.filter { it.parentId == currentParentId }
    }
    val subCounts = remember(allCategories) { allCategories.groupBy { it.parentId }.mapValues { it.value.size } }
    val recCounts = remember(allRecords) { allRecords.groupBy { it.categoryId }.mapValues { it.value.size } }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "مرورگر درختی دسته‌ها",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onCreateCategory(currentParentId) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "افزودن دسته در این سطح")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp)
        ) {
            // Breadcrumb bar
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (currentParentId == null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { currentParentId = null }
                    ) {
                        Text(
                            text = "ریشه",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                items(breadcrumbs, key = { it.id }) { crumb ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (currentParentId == crumb.id) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { currentParentId = crumb.id }
                    ) {
                        Text(
                            text = crumb.name,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (children.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.CreateNewFolder,
                    title = "زیردسته‌ای در این سطح وجود ندارد",
                    subtitle = "برای ایجاد زیرمجموعه در همین سطح از دکمه پایین استفاده کنید.",
                    actionLabel = "ایجاد زیردسته",
                    onAction = { onCreateCategory(currentParentId) }
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(children, key = { it.id }) { cat ->
                        val subs = subCounts[cat.id] ?: 0
                        val recs = recCounts[cat.id] ?: 0
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { currentParentId = cat.id },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(cat.iconName, cat.colorHex, sizeDp = 42)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = cat.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${PersianFormatter.formatInt(subs, prefs.numeralMode)} زیردسته • ${PersianFormatter.formatInt(recs, prefs.numeralMode)} رکورد",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onOpenCategory(cat.id) }) {
                                    Text("باز کردن")
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}
