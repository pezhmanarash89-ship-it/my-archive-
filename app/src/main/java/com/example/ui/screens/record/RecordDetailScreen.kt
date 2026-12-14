package com.example.ui.screens.record

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.data.local.entity.RecordEntity
import com.example.domain.model.AttachmentType
import com.example.domain.model.CategoryBreadcrumb
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.CategoryPickerDialog
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TransactionCard
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter
import com.example.util.RecordExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordDetailScreen(
    recordId: Long,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onEditRecord: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenAttachmentGallery: (Long) -> Unit,
    onOpenImageViewer: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onOpenCategory: (Long) -> Unit
) {
    val context = LocalContext.current
    val record by viewModel.observeRecord(recordId).collectAsStateWithLifecycle(initialValue = null)
    val fieldValues by viewModel.observeFieldValues(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val attachments by viewModel.observeAttachmentsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val tags by viewModel.observeTagsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val linkedRecords by viewModel.observeLinkedRecords(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val linkedTransactions by viewModel.observeTransactionsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val allRecords by viewModel.allActiveRecords.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var definitions by remember { mutableStateOf<List<CustomFieldDefinitionEntity>>(emptyList()) }
    var breadcrumbs by remember { mutableStateOf<List<CategoryBreadcrumb>>(emptyList()) }
    var showMenu by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLinkPicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(record?.categoryId) {
        definitions = viewModel.getEffectiveCustomFields(record?.categoryId)
        breadcrumbs = viewModel.getBreadcrumbs(record?.categoryId)
    }

    val categoryPath = remember(breadcrumbs) {
        if (breadcrumbs.isEmpty()) "بدون دسته‌بندی"
        else breadcrumbs.joinToString(" / ") { it.name }
    }
    val valuesMap = remember(fieldValues) { fieldValues.associateBy { it.fieldDefinitionId } }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "جزئیات رکورد",
                onBack = onBack,
                actions = {
                    record?.let { rec ->
                        IconButton(onClick = { viewModel.setRecordFavorite(rec.id, !rec.isFavorite) }) {
                            Icon(
                                imageVector = if (rec.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "برگزیده",
                                tint = if (rec.isFavorite) Color(0xFFD49B00) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onEditRecord(rec.id) }, modifier = Modifier.testTag("edit_record_button")) {
                            Icon(Icons.Rounded.Edit, contentDescription = "ویرایش")
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "بیشتر")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("کپی کردن رکورد") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.duplicateRecord(rec.id) { copyId ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar("رکورد با موفقیت کپی شد")
                                            }
                                            onOpenRecord(copyId)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("انتقال به دسته‌بندی دیگر") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null) },
                                    onClick = {
                                        showMenu = false
                                        showMoveDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (rec.isArchived) "خروج از بایگانی" else "بایگانی کردن") },
                                    leadingIcon = {
                                        Icon(if (rec.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, null)
                                    },
                                    onClick = {
                                        showMenu = false
                                        viewModel.setRecordArchived(rec.id, !rec.isArchived)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("اشتراک‌گذاری متنی") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = {
                                        showMenu = false
                                        RecordExporter.shareRecordSummary(
                                            context, rec, categoryPath, definitions, fieldValues, tags, attachments, prefs
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("خروجی فایل متنی") },
                                    leadingIcon = { Icon(Icons.Rounded.Description, null) },
                                    onClick = {
                                        showMenu = false
                                        val file = RecordExporter.exportRecordToFile(
                                            context, rec, categoryPath, definitions, fieldValues, tags, prefs
                                        )
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(send, "ارسال فایل خروجی"))
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("انتقال به سطل زباله", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val current = record
        if (current == null) {
            EmptyStateView(
                icon = Icons.Rounded.Description,
                title = "رکورد یافت نشد",
                subtitle = "این رکورد ممکن است حذف شده باشد.",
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
            // Main Header Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = current.categoryId != null) {
                                    current.categoryId?.let(onOpenCategory)
                                }
                        ) {
                            Text(
                                text = categoryPath,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        if (current.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = current.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        MetaRow("تاریخ ثبت:", JalaliCalendar.format(current.createdAt, prefs.dateFormat, prefs.numeralMode, true))
                        MetaRow("آخرین ویرایش:", JalaliCalendar.format(current.updatedAt, prefs.dateFormat, prefs.numeralMode, true))
                        current.eventDate?.let {
                            MetaRow("تاریخ رویداد:", JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode))
                        }
                        current.monetaryAmount?.let {
                            MetaRow(
                                "مبلغ رکورد:",
                                PersianFormatter.formatCurrency(it, prefs.effectiveCurrencyLabel(), prefs.numeralMode),
                                highlight = true
                            )
                        }
                    }
                }
            }

            // Tags
            if (tags.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("برچسب‌ها", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(tag.colorHex).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = tag.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(tag.colorHex),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Custom Fields
            if (definitions.isNotEmpty() || fieldValues.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("اطلاعات اختصاصی", style = MaterialTheme.typography.titleSmall)
                            definitions.forEach { def ->
                                val raw = valuesMap[def.id]?.value ?: ""
                                val display = RecordExporter.formatFieldValueForDisplay(def, raw, prefs)
                                MetaRow("${def.name}:", display)
                            }
                        }
                    }
                }
            }

            // Attachments Section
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
                            Text(
                                text = "پیوست‌ها (${PersianFormatter.formatInt(attachments.size, prefs.numeralMode)})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            TextButton(
                                onClick = { onOpenAttachmentGallery(recordId) },
                                modifier = Modifier.testTag("manage_attachments_button")
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مدیریت و افزودن")
                            }
                        }
                        if (attachments.isEmpty()) {
                            Text(
                                text = "هنوز تصویر یا سندی پیوست نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(attachments, key = { it.id }) { att ->
                                    val isImage = att.attachmentType == AttachmentType.IMAGE.name
                                    val file = viewModel.storageManager.resolveThumbnailOrOriginal(
                                        att.storedRelativePath,
                                        att.thumbnailRelativePath
                                    )
                                    Column(
                                        modifier = Modifier
                                            .width(106.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (isImage) {
                                                    onOpenImageViewer(att.id)
                                                } else {
                                                    val fullFile = viewModel.storageManager.resolveFile(att.storedRelativePath)
                                                    val ok = RecordExporter.openAttachment(context, fullFile, att.mimeType)
                                                    if (!ok) {
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar("برنامه‌ای برای باز کردن این فایل یافت نشد")
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        if (isImage && file.exists()) {
                                            AsyncImage(
                                                model = file,
                                                contentDescription = att.fileName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(106.dp, 88.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(106.dp, 88.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Description,
                                                    contentDescription = att.fileName,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = att.fileName,
                                            style = MaterialTheme.typography.labelSmall,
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

            // Linked Records (Many-to-Many)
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
                            Text(
                                text = "رکوردهای مرتبط (${PersianFormatter.formatInt(linkedRecords.size, prefs.numeralMode)})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            TextButton(
                                onClick = { showLinkPicker = true },
                                modifier = Modifier.testTag("add_record_link_button")
                            ) {
                                Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اتصال رکورد")
                            }
                        }
                        if (linkedRecords.isEmpty()) {
                            Text(
                                text = "هیچ رکورد مرتبطی متصل نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                linkedRecords.forEach { linked ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenRecord(linked.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(linked.title, style = MaterialTheme.typography.titleSmall)
                                                if (linked.description.isNotBlank()) {
                                                    Text(
                                                        linked.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { viewModel.unlinkRecords(recordId, linked.id) }) {
                                                Icon(
                                                    Icons.Rounded.LinkOff,
                                                    contentDescription = "حذف اتصال",
                                                    tint = MaterialTheme.colorScheme.error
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

            // Linked Financial Transactions
            if (linkedTransactions.isNotEmpty()) {
                item {
                    Text(
                        text = "تراکنش‌های مالی مرتبط",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                items(linkedTransactions, key = { "tx_${it.id}" }) { tx ->
                    TransactionCard(
                        transaction = tx,
                        prefs = prefs,
                        onClick = { onOpenTransaction(tx.id) }
                    )
                }
            }
        }
    }

    if (showMoveDialog) {
        CategoryPickerDialog(
            title = "انتقال رکورد به دسته‌بندی",
            categories = allCategories,
            selectedCategoryId = record?.categoryId,
            allowRootOption = true,
            rootLabel = "بدون دسته‌بندی",
            onSelect = { targetId ->
                showMoveDialog = false
                viewModel.moveRecord(recordId, targetId)
                scope.launch { snackbarHostState.showSnackbar("رکورد به دسته‌بندی جدید منتقل شد") }
            },
            onDismiss = { showMoveDialog = false }
        )
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "انتقال به سطل زباله",
            message = "این رکورد به سطل زباله منتقل می‌شود و تا زمانی که به صورت دائمی حذف نشود قابل بازیابی است.",
            confirmText = "انتقال به سطل زباله",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.softDeleteRecord(recordId) { onBack() }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showLinkPicker) {
        val alreadyLinkedIds = linkedRecords.map { it.id }.toSet() + recordId
        val candidates = allRecords.filter { it.id !in alreadyLinkedIds }
        RecordLinkPickerDialog(
            candidates = candidates,
            onSelect = { target ->
                viewModel.linkRecords(recordId, target.id)
                showLinkPicker = false
            },
            onDismiss = { showLinkPicker = false }
        )
    }
}

@Composable
private fun MetaRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun RecordLinkPickerDialog(
    candidates: List<RecordEntity>,
    onSelect: (RecordEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(candidates, query) {
        if (query.isBlank()) candidates
        else candidates.filter {
            it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب رکورد برای اتصال") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("جستجوی رکورد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "رکورد قابل اتصالی یافت نشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelect(item) }
                                    .padding(10.dp)
                            ) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                if (item.description.isNotBlank()) {
                                    Text(
                                        item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
