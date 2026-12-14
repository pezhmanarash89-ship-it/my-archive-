package com.example.ui.screens.record

import androidx.compose.foundation.background
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.domain.model.CustomFieldType
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.CategoryPickerDialog
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.theme.CategoryPalette
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter
import org.json.JSONArray

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecordFormScreen(
    editingRecordId: Long?,
    initialCategoryId: Long?,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val existingAttachments by remember(editingRecordId) {
        if (editingRecordId != null) viewModel.observeAttachmentsForRecord(editingRecordId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val isEditing = editingRecordId != null

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(initialCategoryId) }
    var eventDateMillis by remember { mutableStateOf<Long?>(null) }
    var amountInput by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }
    var selectedTagIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var definitions by remember { mutableStateOf<List<CustomFieldDefinitionEntity>>(emptyList()) }
    val fieldValuesState = remember { mutableStateMapOf<Long, String>() }
    var pendingAttachments by remember { mutableStateOf<List<com.example.ui.components.PendingAttachment>>(emptyList()) }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showEventDatePicker by remember { mutableStateOf(false) }
    var activeDateFieldId by remember { mutableStateOf<Long?>(null) }
    var showQuickTagDialog by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(editingRecordId) {
        if (editingRecordId != null && !initialized) {
            val existing = viewModel.repository.getRecordById(editingRecordId)
            if (existing != null) {
                title = existing.title
                description = existing.description
                categoryId = existing.categoryId
                eventDateMillis = existing.eventDate
                amountInput = existing.monetaryAmount?.toString() ?: ""
                isFavorite = existing.isFavorite
            }
            val vals = viewModel.repository.getFieldValuesForRecordSync(editingRecordId)
            vals.forEach { fieldValuesState[it.fieldDefinitionId] = it.value }
            val tIds = viewModel.repository.let {
                // fetch tag ids
                viewModel.databaseTagIds(editingRecordId)
            }
            selectedTagIds = tIds
            initialized = true
        }
    }

    LaunchedEffect(categoryId) {
        val defs = viewModel.getEffectiveCustomFields(categoryId)
        definitions = defs
        defs.forEach { def ->
            if (!fieldValuesState.containsKey(def.id) && def.defaultValue.isNotBlank()) {
                fieldValuesState[def.id] = def.defaultValue
            }
        }
    }

    val categoryName = remember(categoryId, allCategories) {
        categoryId?.let { id -> allCategories.firstOrNull { it.id == id }?.name } ?: "بدون دسته‌بندی"
    }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = if (isEditing) "ویرایش رکورد" else "ثبت رکورد جدید",
                onBack = onBack
            )
        },
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = { Text("عنوان رکورد *") },
                isError = errorMsg != null,
                supportingText = errorMsg?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("record_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("توضیحات کامل") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("record_description_input")
            )

            // Category picker card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showCategoryPicker = true },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("دسته‌بندی", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(categoryName, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("انتخاب", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }

            // Optional Event Date
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showEventDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تاریخ رویداد (اختیاری)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = eventDateMillis?.let {
                                JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)
                            } ?: "انتخاب نشده",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    if (eventDateMillis != null) {
                        IconButton(onClick = { eventDateMillis = null }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "پاک کردن تاریخ")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = { amountInput = it },
                label = { Text("مبلغ رکورد (${prefs.effectiveCurrencyLabel()}) - اختیاری") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Dynamic Custom Fields Section
            if (definitions.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("فیلدهای اختصاصی دسته‌بندی", style = MaterialTheme.typography.titleMedium)
                        definitions.forEach { def ->
                            val currentVal = fieldValuesState[def.id] ?: ""
                            DynamicCustomFieldInput(
                                def = def,
                                value = currentVal,
                                prefs = prefs,
                                onValueChange = { fieldValuesState[def.id] = it },
                                onPickDate = { activeDateFieldId = def.id }
                            )
                        }
                    }
                }
            }

            // Tags Section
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
                        Text("برچسب‌ها", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { showQuickTagDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("برچسب جدید")
                        }
                    }
                    if (allTags.isEmpty()) {
                        Text(
                            "برچسبی تعریف نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allTags.forEach { tag ->
                                val selected = tag.id in selectedTagIds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                                    },
                                    label = { Text(tag.name) }
                                )
                            }
                        }
                    }
                }
            }

            // Images & Documents Attachments Section
            com.example.ui.components.AttachmentPickerCard(
                title = "تصاویر و اسناد پیوست",
                storageManager = viewModel.storageManager,
                existingAttachments = existingAttachments,
                pendingAttachments = pendingAttachments,
                onAddPending = { added -> pendingAttachments = pendingAttachments + added },
                onRemovePending = { index ->
                    pendingAttachments = pendingAttachments.filterIndexed { i, _ -> i != index }
                },
                onDeleteExisting = { attId -> viewModel.deleteAttachment(attId) },
                onMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )

            // Favorite Switch
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("افزودن به برگزیده‌ها", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }
            }

            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        errorMsg = "عنوان رکورد نمی‌تواند خالی باشد"
                        return@Button
                    }
                    // Validate required custom fields
                    val missingRequired = definitions.firstOrNull {
                        it.isRequired && (fieldValuesState[it.id].isNullOrBlank())
                    }
                    if (missingRequired != null) {
                        errorMsg = "فیلد اجباری «${missingRequired.name}» باید تکمیل شود"
                        return@Button
                    }
                    val parsedAmount = if (amountInput.isBlank()) null else PersianFormatter.parseLongInput(amountInput)
                    if (amountInput.isNotBlank() && parsedAmount == null) {
                        errorMsg = "مبلغ وارد شده معتبر نیست"
                        return@Button
                    }

                    viewModel.saveRecord(
                        recordId = editingRecordId,
                        categoryId = categoryId,
                        title = trimmedTitle,
                        description = description,
                        eventDate = eventDateMillis,
                        monetaryAmount = parsedAmount,
                        isFavorite = isFavorite,
                        customFieldValues = fieldValuesState.toMap(),
                        tagIds = selectedTagIds,
                        pendingAttachments = pendingAttachments
                    ) { savedId ->
                        onSaved(savedId)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_record_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isEditing) "ذخیره تغییرات" else "ثبت رکورد")
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerDialog(
            title = "انتخاب دسته‌بندی رکورد",
            categories = allCategories,
            selectedCategoryId = categoryId,
            allowRootOption = true,
            rootLabel = "بدون دسته‌بندی",
            onSelect = {
                categoryId = it
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showEventDatePicker) {
        JalaliDatePickerDialog(
            initialMillis = eventDateMillis ?: System.currentTimeMillis(),
            numeralMode = prefs.numeralMode,
            onDateSelected = {
                eventDateMillis = it
                showEventDatePicker = false
            },
            onDismiss = { showEventDatePicker = false }
        )
    }

    activeDateFieldId?.let { defId ->
        val existingMillis = fieldValuesState[defId]?.toLongOrNull() ?: System.currentTimeMillis()
        JalaliDatePickerDialog(
            initialMillis = existingMillis,
            numeralMode = prefs.numeralMode,
            onDateSelected = {
                fieldValuesState[defId] = it.toString()
                activeDateFieldId = null
            },
            onDismiss = { activeDateFieldId = null }
        )
    }

    if (showQuickTagDialog) {
        var newTagName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickTagDialog = false },
            title = { Text("ایجاد برچسب جدید") },
            text = {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = { Text("نام برچسب") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newTagName.trim()
                    if (trimmed.isNotEmpty()) {
                        viewModel.createTag(trimmed, CategoryPalette.first()) { res ->
                            res.getOrNull()?.let { newId ->
                                selectedTagIds = selectedTagIds + newId
                            }
                            showQuickTagDialog = false
                        }
                    }
                }) { Text("ایجاد") }
            },
            dismissButton = {
                TextButton(onClick = { showQuickTagDialog = false }) { Text("انصراف") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DynamicCustomFieldInput(
    def: CustomFieldDefinitionEntity,
    value: String,
    prefs: com.example.domain.model.AppPreferences,
    onValueChange: (String) -> Unit,
    onPickDate: () -> Unit
) {
    val label = def.name + if (def.isRequired) " *" else ""
    val type = CustomFieldType.fromString(def.fieldType)
    val options = remember(def.optionsJson) {
        runCatching {
            val arr = JSONArray(def.optionsJson)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    when (type) {
        CustomFieldType.SHORT_TEXT -> {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        CustomFieldType.LONG_TEXT -> {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        }
        CustomFieldType.INTEGER, CustomFieldType.CURRENCY -> {
            OutlinedTextField(
                value = value,
                onValueChange = { onValueChange(PersianFormatter.toEnglishDigits(it)) },
                label = { Text(if (type == CustomFieldType.CURRENCY) "$label (${prefs.effectiveCurrencyLabel()})" else label) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        CustomFieldType.DECIMAL -> {
            OutlinedTextField(
                value = value,
                onValueChange = { onValueChange(PersianFormatter.toEnglishDigits(it)) },
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        CustomFieldType.DATE -> {
            val display = value.toLongOrNull()?.let {
                JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)
            } ?: "انتخاب تاریخ"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable(onClick = onPickDate)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                    Text(display, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.Rounded.CalendarToday, contentDescription = "انتخاب تاریخ")
            }
        }
        CustomFieldType.BOOLEAN -> {
            val checked = value == "true"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onValueChange((!checked).toString()) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = checked, onCheckedChange = { onValueChange(it.toString()) })
            }
        }
        CustomFieldType.SINGLE_CHOICE -> {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = value.ifBlank { "انتخاب کنید" },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(label) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    options.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                                onValueChange(opt)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
        CustomFieldType.MULTI_CHOICE -> {
            val selectedSet = remember(value) {
                runCatching {
                    val arr = JSONArray(value)
                    List(arr.length()) { arr.getString(it) }.toSet()
                }.getOrDefault(emptySet())
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                options.forEach { opt ->
                    val checked = opt in selectedSet
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (checked) selectedSet - opt else selectedSet + opt
                                onValueChange(JSONArray(next.toList()).toString())
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                val next = if (checked) selectedSet - opt else selectedSet + opt
                                onValueChange(JSONArray(next.toList()).toString())
                            }
                        )
                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

private suspend fun ArchiveViewModel.databaseTagIds(recordId: Long): Set<Long> {
    return observeTagsForRecord(recordId).firstOrNull()
        ?.map { it.id }?.toSet() ?: emptySet()
}
