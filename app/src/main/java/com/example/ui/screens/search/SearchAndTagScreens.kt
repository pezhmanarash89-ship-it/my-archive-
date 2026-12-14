package com.example.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.TagEntity
import com.example.domain.model.SearchFilter
import com.example.domain.model.SearchResultItem
import com.example.domain.model.TransactionType
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.CategoryPickerDialog
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.theme.CategoryPalette
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchScreen(
    viewModel: ArchiveViewModel,
    onOpenSearchResults: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit
) {
    val filter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var showCategoryPicker by remember { mutableStateOf(false) }
    var pickingDateFrom by remember { mutableStateOf(false) }
    var pickingDateTo by remember { mutableStateOf(false) }
    var minAmountText by remember(filter.minAmount) { mutableStateOf(filter.minAmount?.toString() ?: "") }
    var maxAmountText by remember(filter.maxAmount) { mutableStateOf(filter.maxAmount?.toString() ?: "") }

    val selectedCatName = remember(filter.categoryId, allCategories) {
        filter.categoryId?.let { id -> allCategories.firstOrNull { it.id == id }?.name } ?: "همه دسته‌ها"
    }

    val suggestions = remember(filter.query, allCategories, allTags) {
        val q = filter.query.trim()
        if (q.isEmpty()) emptyList()
        else {
            val catMatches = allCategories.filter { it.name.contains(q, true) }.map { it.name }
            val tagMatches = allTags.filter { it.name.contains(q, true) }.map { it.name }
            (catMatches + tagMatches).distinct().take(6)
        }
    }

    fun triggerSearch() {
        viewModel.updateSearchFilter {
            it.copy(
                minAmount = PersianFormatter.parseLongInput(minAmountText),
                maxAmount = PersianFormatter.parseLongInput(maxAmountText)
            )
        }
        viewModel.executeSearch(saveHistory = true)
        onOpenSearchResults()
    }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "جستجوی سراسری",
                actions = {
                    TextButton(onClick = {
                        minAmountText = ""
                        maxAmountText = ""
                        viewModel.updateSearchFilter { SearchFilter() }
                    }) {
                        Text("بازنشانی")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { q -> viewModel.updateSearchFilter { it.copy(query = q) } },
                    label = { Text("جستجو در عنوان، توضیحات، فیلدها، برچسب‌ها و مالی") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchFilter { it.copy(query = "") } }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "پاک کردن")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                )
            }

            if (suggestions.isNotEmpty()) {
                item {
                    Column {
                        Text("پیشنهادهای جستجو", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.forEach { s ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        viewModel.updateSearchFilter { it.copy(query = s) }
                                        triggerSearch()
                                    },
                                    label = { Text(s) }
                                )
                            }
                        }
                    }
                }
            }

            if (recentSearches.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("جستجوهای اخیر", style = MaterialTheme.typography.titleSmall)
                                }
                                TextButton(onClick = { viewModel.clearRecentSearches() }) {
                                    Text("پاک کردن همه")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                recentSearches.forEach { item ->
                                    InputChip(
                                        selected = false,
                                        onClick = {
                                            viewModel.updateSearchFilter { it.copy(query = item.query) }
                                            triggerSearch()
                                        },
                                        label = { Text(item.query) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Rounded.Clear,
                                                contentDescription = "حذف",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { viewModel.deleteRecentSearch(item.query) }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Type & Scope Filters
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("فیلترهای پیشرفته", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = filter.includeRecords,
                                onClick = { viewModel.updateSearchFilter { it.copy(includeRecords = !it.includeRecords) } },
                                label = { Text("رکوردهای بایگانی") }
                            )
                            FilterChip(
                                selected = filter.includeTransactions,
                                onClick = { viewModel.updateSearchFilter { it.copy(includeTransactions = !it.includeTransactions) } },
                                label = { Text("تراکنش‌های مالی") }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("شامل موارد بایگانی‌شده", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = filter.includeArchived,
                                onCheckedChange = { checked ->
                                    viewModel.updateSearchFilter { it.copy(includeArchived = checked) }
                                }
                            )
                        }

                        // Category Filter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { showCategoryPicker = true }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("دسته: $selectedCatName", modifier = Modifier.weight(1f))
                            if (filter.categoryId != null) {
                                IconButton(onClick = { viewModel.updateSearchFilter { it.copy(categoryId = null) } }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "حذف فیلتر دسته")
                                }
                            }
                        }

                        // Tag Filter
                        if (allTags.isNotEmpty()) {
                            Text("فیلتر برچسب:", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                allTags.forEach { tag ->
                                    FilterChip(
                                        selected = filter.tagId == tag.id,
                                        onClick = {
                                            viewModel.updateSearchFilter {
                                                it.copy(tagId = if (it.tagId == tag.id) null else tag.id)
                                            }
                                        },
                                        label = { Text(tag.name) }
                                    )
                                }
                            }
                        }

                        // Date Range
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = filter.dateFromMillis != null,
                                onClick = { pickingDateFrom = true },
                                label = {
                                    Text(
                                        filter.dateFromMillis?.let {
                                            "از ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}"
                                        } ?: "از تاریخ"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = filter.dateToMillis != null,
                                onClick = { pickingDateTo = true },
                                label = {
                                    Text(
                                        filter.dateToMillis?.let {
                                            "تا ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}"
                                        } ?: "تا تاریخ"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Amount Range
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minAmountText,
                                onValueChange = { minAmountText = PersianFormatter.toEnglishDigits(it) },
                                label = { Text("حداقل مبلغ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxAmountText,
                                onValueChange = { maxAmountText = PersianFormatter.toEnglishDigits(it) },
                                label = { Text("حداکثر مبلغ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { triggerSearch() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("execute_search_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("جستجو و نمایش نتایج")
                }
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerDialog(
            title = "فیلتر دسته‌بندی",
            categories = allCategories,
            selectedCategoryId = filter.categoryId,
            allowRootOption = true,
            rootLabel = "همه دسته‌بندی‌ها",
            onSelect = { id ->
                viewModel.updateSearchFilter { it.copy(categoryId = id) }
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (pickingDateFrom) {
        JalaliDatePickerDialog(
            initialMillis = filter.dateFromMillis ?: System.currentTimeMillis(),
            numeralMode = prefs.numeralMode,
            onDateSelected = { millis ->
                viewModel.updateSearchFilter { it.copy(dateFromMillis = millis - 43_200_000L) }
                pickingDateFrom = false
            },
            onDismiss = { pickingDateFrom = false }
        )
    }

    if (pickingDateTo) {
        JalaliDatePickerDialog(
            initialMillis = filter.dateToMillis ?: System.currentTimeMillis(),
            numeralMode = prefs.numeralMode,
            onDateSelected = { millis ->
                viewModel.updateSearchFilter { it.copy(dateToMillis = millis + 43_200_000L) }
                pickingDateTo = false
            },
            onDismiss = { pickingDateTo = false }
        )
    }
}

@Composable
fun SearchResultsScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit
) {
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val filter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "نتایج جستجو (${PersianFormatter.formatInt(results.size, prefs.numeralMode)})",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            if (filter.query.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "عبارت جستجو: «${filter.query}»",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            if (results.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Search,
                    title = "نتیجه‌ای یافت نشد",
                    subtitle = "عبارت دیگری را امتحان کنید یا فیلترهای تاریخ و مبلغ را تغییر دهید."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(results) { item ->
                        when (item) {
                            is SearchResultItem.RecordMatch -> {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenRecord(item.recordId) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "رکورد • ${item.matchedIn}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            item.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(item.categoryName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                JalaliCalendar.format(item.updatedAt, prefs.dateFormat, prefs.numeralMode),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            is SearchResultItem.TransactionMatch -> {
                                val isIncome = item.type == TransactionType.INCOME
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenTransaction(item.transactionId) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            Text(
                                                text = PersianFormatter.formatCurrency(
                                                    item.amount,
                                                    prefs.effectiveCurrencyLabel(),
                                                    prefs.numeralMode
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isIncome) IncomeGreen else ExpenseRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "${if (isIncome) "درآمد" else "هزینه"} • ${item.financialCategory} • ${
                                                JalaliCalendar.format(item.transactionDate, prefs.dateFormat, prefs.numeralMode)
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsManagerScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenRecordsForTag: (Long) -> Unit
) {
    val tags by viewModel.allTags.collectAsStateWithLifecycle()
    var showCreateOrEditDialog by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<TagEntity?>(null) }
    var deletingTag by remember { mutableStateOf<TagEntity?>(null) }

    Scaffold(
        topBar = { ArchiveTopBar(title = "مدیریت برچسب‌ها", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTag = null
                    showCreateOrEditDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "برچسب جدید")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            if (tags.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Label,
                    title = "هنوز برچسبی ساخته نشده است",
                    subtitle = "برچسب‌هایی مانند مهم، فوری، در حال پیگیری، شخصی یا کاری ایجاد کنید.",
                    actionLabel = "ایجاد برچسب",
                    onAction = {
                        editingTag = null
                        showCreateOrEditDialog = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(tags, key = { it.id }) { tag ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenRecordsForTag(tag.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(tag.colorHex))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(tag.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    editingTag = tag
                                    showCreateOrEditDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "ویرایش برچسب")
                                }
                                IconButton(onClick = { deletingTag = tag }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف برچسب", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showCreateOrEditDialog) {
        var name by remember(editingTag) { mutableStateOf(editingTag?.name ?: "") }
        var colorHex by remember(editingTag) { mutableLongStateOf(editingTag?.colorHex ?: CategoryPalette.first()) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateOrEditDialog = false },
            title = { Text(if (editingTag == null) "برچسب جدید" else "ویرایش برچسب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            error = null
                        },
                        label = { Text("نام برچسب") },
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryPalette.forEach { c ->
                            val selected = c == colorHex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        if (selected) 2.5.dp else 0.dp,
                                        if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable { colorHex = c },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "نام برچسب الزامی است"
                        return@TextButton
                    }
                    val current = editingTag
                    if (current == null) {
                        viewModel.createTag(trimmed, colorHex) { res ->
                            if (res.isSuccess) showCreateOrEditDialog = false
                            else error = "برچسبی با این نام قبلاً ثبت شده است"
                        }
                    } else {
                        viewModel.updateTag(current.copy(name = trimmed, colorHex = colorHex))
                        showCreateOrEditDialog = false
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateOrEditDialog = false }) { Text("انصراف") }
            }
        )
    }

    deletingTag?.let { target ->
        ConfirmationDialog(
            title = "حذف برچسب",
            message = "آیا از حذف برچسب «${target.name}» اطمینان دارید؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteTag(target.id)
                deletingTag = null
            },
            onDismiss = { deletingTag = null }
        )
    }
}
