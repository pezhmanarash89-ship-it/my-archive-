package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PersianDateFormat
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RecordCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDark
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter

@Composable
fun HomeScreen(
    viewModel: ArchiveViewModel,
    onCreateCategory: () -> Unit,
    onCreateRecord: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCategory: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenAllRecords: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenAttachments: () -> Unit
) {
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val favoriteCategories by viewModel.favoriteCategories.collectAsStateWithLifecycle()
    val allCategories by viewModel.allActiveCategories.collectAsStateWithLifecycle()
    val recentRecords by viewModel.recentCreatedRecords.collectAsStateWithLifecycle()
    val modifiedRecords by viewModel.recentlyModifiedRecords.collectAsStateWithLifecycle()

    val categoryNameMap = allCategories.associate { it.id to it.name }
    val todayLabel = JalaliCalendar.format(
        System.currentTimeMillis(),
        PersianDateFormat.FULL_WITH_WEEKDAY,
        prefs.numeralMode
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(NavyPrimary, NavyPrimaryDark)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "آرشیو من",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "آفلاین و امن",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    val netBalance = stats.totalIncome - stats.totalExpense
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenFinance),
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "تراز مالی خالص",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = PersianFormatter.formatCurrency(
                                        netBalance,
                                        prefs.effectiveCurrencyLabel(),
                                        prefs.numeralMode
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "داشبورد مالی",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Real Database Statistics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = "دسته‌بندی‌ها",
                        count = PersianFormatter.formatInt(stats.totalCategories, prefs.numeralMode),
                        icon = Icons.Rounded.Folder,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenArchive,
                        modifier = Modifier.weight(1f).testTag("stat_categories")
                    )
                    DashboardStatCard(
                        title = "رکوردها",
                        count = PersianFormatter.formatInt(stats.totalRecords, prefs.numeralMode),
                        icon = Icons.Rounded.Description,
                        accent = Color(0xFF1E6B7B),
                        onClick = onOpenAllRecords,
                        modifier = Modifier.weight(1f).testTag("stat_records")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = "پیوست‌ها",
                        count = PersianFormatter.formatInt(stats.totalAttachments, prefs.numeralMode),
                        icon = Icons.Rounded.AttachFile,
                        accent = Color(0xFF5E35B1),
                        onClick = onOpenAttachments,
                        modifier = Modifier.weight(1f).testTag("stat_attachments")
                    )
                    DashboardStatCard(
                        title = "تراکنش‌های مالی",
                        count = PersianFormatter.formatInt(stats.totalTransactions, prefs.numeralMode),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = IncomeGreen,
                        onClick = onOpenFinance,
                        modifier = Modifier.weight(1f).testTag("stat_transactions")
                    )
                }
            }
        }

        // Quick Actions
        item {
            Column {
                Text(
                    text = "دسترسی سریع",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        QuickActionButton(
                            label = "ایجاد دسته",
                            icon = Icons.Rounded.CreateNewFolder,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            onClick = onCreateCategory,
                            tag = "quick_create_category"
                        )
                    }
                    item {
                        QuickActionButton(
                            label = "ثبت رکورد",
                            icon = Icons.Rounded.NoteAdd,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onCreateRecord,
                            tag = "quick_create_record"
                        )
                    }
                    item {
                        QuickActionButton(
                            label = "ثبت هزینه",
                            icon = Icons.Rounded.ArrowUpward,
                            containerColor = Color(0xFFFCEAEA),
                            contentColor = ExpenseRed,
                            onClick = onAddExpense,
                            tag = "quick_add_expense"
                        )
                    }
                    item {
                        QuickActionButton(
                            label = "ثبت درآمد",
                            icon = Icons.Rounded.ArrowDownward,
                            containerColor = Color(0xFFE5F4EC),
                            contentColor = IncomeGreen,
                            onClick = onAddIncome,
                            tag = "quick_add_income"
                        )
                    }
                    item {
                        QuickActionButton(
                            label = "جستجو",
                            icon = Icons.Rounded.Search,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = onOpenSearch,
                            tag = "quick_search"
                        )
                    }
                }
            }
        }

        // Favorite Categories
        if (favoriteCategories.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFD49B00),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "دسته‌های برگزیده",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(onClick = onOpenArchive) {
                            Text("همه دسته‌ها")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favoriteCategories, key = { it.id }) { cat ->
                            Card(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenCategory(cat.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    CategoryIconBadge(
                                        iconName = cat.iconName,
                                        colorHex = cat.colorHex,
                                        sizeDp = 38
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Empty state if database has no data at all
        if (stats.totalCategories == 0 && stats.totalRecords == 0 && stats.totalTransactions == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.Add,
                        title = "آرشیو شما هنوز خالی است",
                        subtitle = "با ایجاد اولین دسته‌بندی یا ثبت یک رکورد، سازمان‌دهی اطلاعات شخصی و کاری خود را آغاز کنید.",
                        actionLabel = "ایجاد اولین دسته‌بندی",
                        onAction = onCreateCategory
                    )
                }
            }
        }

        // Recent Created Records
        if (recentRecords.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "جدیدترین رکوردها",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onOpenAllRecords) {
                        Text("مشاهده همه")
                    }
                }
            }
            items(recentRecords.take(4), key = { "recent_${it.id}" }) { record ->
                RecordCard(
                    record = record,
                    categoryName = record.categoryId?.let { categoryNameMap[it] } ?: "بدون دسته‌بندی",
                    prefs = prefs,
                    onClick = { onOpenRecord(record.id) }
                )
            }
        }

        // Recently Modified Records
        if (modifiedRecords.isNotEmpty()) {
            item {
                Text(
                    text = "آخرین ویرایش‌ها",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(modifiedRecords.take(4), key = { "mod_${it.id}" }) { record ->
                RecordCard(
                    record = record,
                    categoryName = record.categoryId?.let { categoryNameMap[it] } ?: "بدون دسته‌بندی",
                    prefs = prefs,
                    onClick = { onOpenRecord(record.id) }
                )
            }
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    count: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = count,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .width(96.dp)
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
