package com.example.ui.screens.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.CategoryIconCatalog
import com.example.ui.components.CategoryPickerDialog
import com.example.ui.theme.CategoryPalette
import com.example.ui.viewmodel.ArchiveViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryFormScreen(
    editingCategoryId: Long?,
    initialParentId: Long?,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val isEditing = editingCategoryId != null

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var parentId by remember { mutableStateOf(initialParentId) }
    var iconName by remember { mutableStateOf("folder") }
    var colorHex by remember { mutableLongStateOf(CategoryPalette.first()) }
    var isFavorite by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showParentPicker by remember { mutableStateOf(false) }
    var excludedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(editingCategoryId) {
        if (editingCategoryId != null && !initialized) {
            val existing = viewModel.repository.getCategoryById(editingCategoryId)
            if (existing != null) {
                name = existing.name
                description = existing.description
                parentId = existing.parentId
                iconName = existing.iconName
                colorHex = existing.colorHex
                isFavorite = existing.isFavorite
            }
            excludedIds = viewModel.getDescendantIds(editingCategoryId).toSet()
            initialized = true
        }
    }

    val parentName = remember(parentId, allCategories) {
        parentId?.let { id -> allCategories.firstOrNull { it.id == id }?.name } ?: "سطح اصلی (بدون والد)"
    }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = if (isEditing) "ویرایش دسته‌بندی" else "ایجاد دسته‌بندی جدید",
                onBack = onBack
            )
        }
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
                value = name,
                onValueChange = {
                    name = it
                    errorMsg = null
                },
                label = { Text("نام دسته‌بندی *") },
                isError = errorMsg != null,
                supportingText = errorMsg?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("توضیحات (اختیاری)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            // Parent Selector
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showParentPicker = true },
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
                        Text("دسته والد", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(parentName, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("تغییر", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }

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
                    Text("افزودن به دسته‌های برگزیده", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }
            }

            // Color Picker
            Text("رنگ دسته‌بندی", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryPalette.forEach { colorVal ->
                    val selected = colorVal == colorHex
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(colorVal))
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorHex = colorVal },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "انتخاب‌شده", tint = Color.White)
                        }
                    }
                }
            }

            // Icon Picker
            Text("آیکون دسته‌بندی", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryIconCatalog.options.forEach { opt ->
                    val selected = opt.key == iconName
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) Color(colorHex).copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(colorHex) else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { iconName = opt.key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = opt.icon,
                            contentDescription = opt.label,
                            tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        errorMsg = "لطفاً نام دسته‌بندی را وارد کنید"
                        return@Button
                    }
                    if (editingCategoryId == null) {
                        viewModel.createCategory(
                            name = trimmed,
                            parentId = parentId,
                            description = description,
                            iconName = iconName,
                            colorHex = colorHex,
                            isFavorite = isFavorite
                        ) { newId ->
                            onSaved(newId)
                        }
                    } else {
                        viewModel.updateCategory(
                            id = editingCategoryId,
                            name = trimmed,
                            newParentId = parentId,
                            description = description,
                            iconName = iconName,
                            colorHex = colorHex,
                            isFavorite = isFavorite
                        ) { result ->
                            if (result.isSuccess) {
                                onSaved(editingCategoryId)
                            } else {
                                errorMsg = result.exceptionOrNull()?.message ?: "خطا در ذخیره دسته‌بندی"
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_category_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isEditing) "ذخیره تغییرات" else "ایجاد دسته‌بندی")
            }
        }
    }

    if (showParentPicker) {
        CategoryPickerDialog(
            title = "انتخاب دسته والد",
            categories = allCategories,
            selectedCategoryId = parentId,
            allowRootOption = true,
            rootLabel = "سطح اصلی (بدون والد)",
            excludedCategoryIds = excludedIds,
            onSelect = {
                parentId = it
                showParentPicker = false
            },
            onDismiss = { showParentPicker = false }
        )
    }
}
