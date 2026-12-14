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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.domain.model.CustomFieldType
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.viewmodel.ArchiveViewModel
import org.json.JSONArray

@Composable
fun CustomFieldEditorScreen(
    categoryId: Long,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val category by viewModel.observeCategory(categoryId).collectAsStateWithLifecycle(initialValue = null)
    val fields by viewModel.observeCustomFieldsForCategory(categoryId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var editingField by remember { mutableStateOf<CustomFieldDefinitionEntity?>(null) }
    var showFieldDialog by remember { mutableStateOf(false) }
    var deletingField by remember { mutableStateOf<CustomFieldDefinitionEntity?>(null) }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "فیلدهای سفارشی ${category?.name ?: ""}",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingField = null
                    showFieldDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_custom_field")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزودن فیلد")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            if (fields.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Tune,
                    title = "هنوز فیلد سفارشی تعریف نشده است",
                    subtitle = "برای این دسته‌بندی فیلدهایی مانند مدل، سال، شماره شاسی، آدرس یا وضعیت تعریف کنید تا فرم رکوردها به صورت خودکار ساخته شود.",
                    actionLabel = "افزودن اولین فیلد",
                    onAction = {
                        editingField = null
                        showFieldDialog = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(fields, key = { _, f -> f.id }) { idx, field ->
                        val type = CustomFieldType.fromString(field.fieldType)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = field.name + if (field.isRequired) " *" else "",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "نوع: ${type.persianLabel}" +
                                            if (field.defaultValue.isNotBlank()) " • پیش‌فرض: ${field.defaultValue}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(onClick = {
                                        val mutable = fields.map { it.id }.toMutableList()
                                        val tmp = mutable[idx - 1]
                                        mutable[idx - 1] = mutable[idx]
                                        mutable[idx] = tmp
                                        viewModel.reorderCustomFields(mutable)
                                    }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا")
                                    }
                                }
                                if (idx < fields.lastIndex) {
                                    IconButton(onClick = {
                                        val mutable = fields.map { it.id }.toMutableList()
                                        val tmp = mutable[idx + 1]
                                        mutable[idx + 1] = mutable[idx]
                                        mutable[idx] = tmp
                                        viewModel.reorderCustomFields(mutable)
                                    }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین")
                                    }
                                }
                                IconButton(onClick = {
                                    editingField = field
                                    showFieldDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "ویرایش فیلد")
                                }
                                IconButton(onClick = { deletingField = field }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف فیلد",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showFieldDialog) {
        CustomFieldEditDialog(
            initial = editingField,
            onDismiss = { showFieldDialog = false },
            onSave = { name, type, options, defaultVal, required ->
                viewModel.saveCustomField(
                    id = editingField?.id,
                    categoryId = categoryId,
                    name = name,
                    fieldType = type,
                    options = options,
                    defaultValue = defaultVal,
                    isRequired = required
                ) {
                    showFieldDialog = false
                }
            }
        )
    }

    deletingField?.let { target ->
        ConfirmationDialog(
            title = "حذف فیلد سفارشی",
            message = "آیا از حذف فیلد «${target.name}» اطمینان دارید؟ مقادیر ثبت‌شده قبلی برای این فیلد حذف خواهند شد.",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteCustomField(target.id)
                deletingField = null
            },
            onDismiss = { deletingField = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomFieldEditDialog(
    initial: CustomFieldDefinitionEntity?,
    onDismiss: () -> Unit,
    onSave: (String, CustomFieldType, List<String>, String, Boolean) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var selectedType by remember(initial) {
        mutableStateOf(initial?.let { CustomFieldType.fromString(it.fieldType) } ?: CustomFieldType.SHORT_TEXT)
    }
    var optionsText by remember(initial) {
        val list = initial?.let {
            runCatching {
                val arr = JSONArray(it.optionsJson)
                List(arr.length()) { i -> arr.getString(i) }
            }.getOrDefault(emptyList())
        } ?: emptyList()
        mutableStateOf(list.joinToString("\n"))
    }
    var defaultValue by remember(initial) { mutableStateOf(initial?.defaultValue ?: "") }
    var isRequired by remember(initial) { mutableStateOf(initial?.isRequired ?: false) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val needsOptions = selectedType == CustomFieldType.SINGLE_CHOICE || selectedType == CustomFieldType.MULTI_CHOICE

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "افزودن فیلد سفارشی" else "ویرایش فیلد سفارشی")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("نام فیلد *") },
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_field_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedType.persianLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("نوع فیلد") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        CustomFieldType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.persianLabel) },
                                onClick = {
                                    selectedType = type
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (needsOptions) {
                    OutlinedTextField(
                        value = optionsText,
                        onValueChange = { optionsText = it },
                        label = { Text("گزینه‌ها (هر گزینه در یک خط)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = defaultValue,
                    onValueChange = { defaultValue = it },
                    label = { Text("مقدار پیش‌فرض (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isRequired = !isRequired }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("فیلد اجباری باشد")
                    Switch(checked = isRequired, onCheckedChange = { isRequired = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorText = "نام فیلد الزامی است"
                        return@TextButton
                    }
                    val opts = optionsText.split("\n", "،", ",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    onSave(name.trim(), selectedType, opts, defaultValue.trim(), isRequired)
                },
                modifier = Modifier.testTag("save_custom_field_button")
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
