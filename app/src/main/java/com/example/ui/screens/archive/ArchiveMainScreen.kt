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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.PersianFormatter

@Composable
fun ArchiveMainScreen(
    viewModel: ArchiveViewModel,
    onOpenCategory: (Long) -> Unit,
    onCreateCategory: () -> Unit,
    onOpenNestedBrowser: () -> Unit,
    onOpenAllRecords: () -> Unit,
    onOpenUncategorizedRecords: () -> Unit,
    onOpenArchivedRecords: () -> Unit,
    onOpenTagsManager: () -> Unit
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val archivedCategories by viewModel.archivedCategories.collectAsStateWithLifecycle()
    val allRecords by viewModel.allActiveRecords.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val rootCategories = remember(categories) { categories.filter { it.parentId == null } }
    val childCountMap = remember(categories) { categories.groupBy { it.parentId }.mapValues { it.value.size } }
    val recordCountMap = remember(allRecords) { allRecords.groupBy { it.categoryId }.mapValues { it.value.size } }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "بایگانی و دسته‌بندی‌ها",
                actions = {
                    IconButton(
                        onClick = onOpenTagsManager,
                        modifier = Modifier.testTag("archive_tags_button")
                    ) {
                        Icon(Icons.Rounded.Label, contentDescription = "مدیریت برچسب‌ها")
                    }
                    IconButton(
                        onClick = onOpenNestedBrowser,
                        modifier = Modifier.testTag("archive_tree_button")
                    ) {
                        Icon(Icons.Rounded.AccountTree, contentDescription = "مرورگر درختی دسته‌ها")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateCategory,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_create_category")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "دسته‌بندی جدید")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            // Shortcut strip for Tree Browser, All Records, Uncategorized, Archived Records
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArchiveQuickChip(
                    label = "درخت دسته‌ها",
                    icon = Icons.Rounded.AccountTree,
                    onClick = onOpenNestedBrowser,
                    modifier = Modifier.weight(1f)
                )
                ArchiveQuickChip(
                    label = "همه رکوردها",
                    icon = Icons.Rounded.Description,
                    onClick = onOpenAllRecords,
                    modifier = Modifier.weight(1f)
                )
                ArchiveQuickChip(
                    label = "بایگانی‌شده",
                    icon = Icons.Rounded.Archive,
                    onClick = onOpenArchivedRecords,
                    modifier = Modifier.weight(1f)
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("دسته‌های اصلی (${PersianFormatter.formatInt(rootCategories.size, prefs.numeralMode)})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("بایگانی‌شده (${PersianFormatter.formatInt(archivedCategories.size, prefs.numeralMode)})") }
                )
            }

            if (selectedTab == 0) {
                if (rootCategories.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.CreateNewFolder,
                        title = "هنوز دسته‌بندی ساخته نشده است",
                        subtitle = "دسته‌بندی‌های اصلی خود را بسازید و داخل هر کدام بی‌نهایت زیردسته تعریف کنید.",
                        actionLabel = "ایجاد دسته‌بندی",
                        onAction = onCreateCategory
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(rootCategories, key = { _, c -> c.id }) { index, cat ->
                            val subCount = childCountMap[cat.id] ?: 0
                            val recCount = recordCountMap[cat.id] ?: 0
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenCategory(cat.id) }
                                    .testTag("category_card_${cat.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryIconBadge(
                                        iconName = cat.iconName,
                                        colorHex = cat.colorHex,
                                        sizeDp = 46
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${PersianFormatter.formatInt(subCount, prefs.numeralMode)} زیردسته • ${PersianFormatter.formatInt(recCount, prefs.numeralMode)} رکورد مستقیم",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (index > 0) {
                                        IconButton(
                                            onClick = { viewModel.swapCategoryOrder(cat.id, rootCategories[index - 1].id) }
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "انتقال به بالا")
                                        }
                                    }
                                    if (index < rootCategories.lastIndex) {
                                        IconButton(
                                            onClick = { viewModel.swapCategoryOrder(cat.id, rootCategories[index + 1].id) }
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "انتقال به پایین")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val uncatCount = recordCountMap[null] ?: 0
                            if (uncatCount > 0) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenUncategorizedRecords),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.FolderOff, contentDescription = null)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "رکوردهای بدون دسته‌بندی (${PersianFormatter.formatInt(uncatCount, prefs.numeralMode)})",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            } else {
                if (archivedCategories.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Archive,
                        title = "دسته‌بندی بایگانی‌شده‌ای وجود ندارد",
                        subtitle = "دسته‌بندی‌هایی که بایگانی کنید در اینجا قابل بازیابی هستند."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(archivedCategories, key = { _, c -> c.id }) { _, cat ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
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
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { viewModel.setCategoryArchived(cat.id, false) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Unarchive,
                                            contentDescription = "بازیابی دسته‌بندی",
                                            tint = MaterialTheme.colorScheme.primary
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

@Composable
private fun ArchiveQuickChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
