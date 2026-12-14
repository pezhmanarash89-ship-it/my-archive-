package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.backup.BackupManager
import com.example.domain.model.BackupSummary
import com.example.domain.model.CurrencyUnit
import com.example.domain.model.NumeralMode
import com.example.domain.model.PersianDateFormat
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: ArchiveViewModel,
    onOpenBackup: () -> Unit,
    onOpenRestore: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenTags: () -> Unit,
    onOpenAttachments: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val storageBytes = remember(stats.totalAttachments) {
        viewModel.storageManager.calculateTotalStorageBytes()
    }
    var customCurrency by remember(prefs.customCurrencyLabel) {
        mutableStateOf(prefs.customCurrencyLabel)
    }
    var showAboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { ArchiveTopBar(title = "تنظیمات") }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Navigation Shortcuts
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.Backup,
                            title = "پشتیبان‌گیری کامل (ZIP)",
                            subtitle = "ذخیره تمام داده‌ها و پیوست‌ها در فایل آفلاین",
                            onClick = onOpenBackup,
                            tag = "settings_backup_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Restore,
                            title = "بازیابی از فایل پشتیبان",
                            subtitle = "بازگردانی ایمن اطلاعات با بررسی یکپارچگی",
                            onClick = onOpenRestore,
                            tag = "settings_restore_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Security,
                            title = "امنیت و قفل برنامه",
                            subtitle = if (prefs.isPinEnabled) "قفل پین فعال است" else "غیرفعال",
                            onClick = onOpenSecurity,
                            tag = "settings_security_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = "سطل زباله",
                            subtitle = "مدیریت و بازیابی موارد حذف‌شده",
                            onClick = onOpenTrash,
                            tag = "settings_trash_row"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Label,
                            title = "مدیریت برچسب‌ها",
                            subtitle = "ایجاد، ویرایش و رنگ‌بندی برچسب‌ها",
                            onClick = onOpenTags
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = "گالری پیوست‌ها",
                            subtitle = "فضای مصرف‌شده: ${PersianFormatter.formatFileSize(storageBytes, prefs.numeralMode)}",
                            onClick = onOpenAttachments
                        )
                    }
                }
            }

            // Theme Mode
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("پوسته نمایش", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        val themeOptions = listOf(
                            ThemeMode.LIGHT to "روشن (پیش‌فرض)",
                            ThemeMode.DARK to "تاریک",
                            ThemeMode.SYSTEM to "هماهنگ با سیستم"
                        )
                        themeOptions.forEach { (mode, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setThemeMode(mode) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) }
                                )
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Date & Numeral Preferences
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("تقویم شمسی و اعداد", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        PersianDateFormat.entries.forEach { fmt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setDateFormat(fmt) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.dateFormat == fmt,
                                    onClick = { viewModel.setDateFormat(fmt) }
                                )
                                Text(fmt.persianLabel, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        NumeralMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setNumeralMode(mode) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.numeralMode == mode,
                                    onClick = { viewModel.setNumeralMode(mode) }
                                )
                                Text(mode.persianLabel, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Currency Selection
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("واحد پول", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        CurrencyUnit.entries.forEach { unit ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setCurrency(unit, customCurrency) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.currencyUnit == unit,
                                    onClick = { viewModel.setCurrency(unit, customCurrency) }
                                )
                                Text(unit.persianLabel, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (prefs.currencyUnit == CurrencyUnit.CUSTOM) {
                            OutlinedTextField(
                                value = customCurrency,
                                onValueChange = {
                                    customCurrency = it
                                    viewModel.setCurrency(CurrencyUnit.CUSTOM, it)
                                },
                                label = { Text("عنوان واحد پول دلخواه") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                        }
                    }
                }
            }

            // Storage & About
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("فضای ذخیره‌سازی پیوست‌ها", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    PersianFormatter.formatFileSize(storageBytes, prefs.numeralMode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Rounded.Info,
                            title = "درباره آرشیو من",
                            subtitle = "نسخه ${PersianFormatter.formatDigits("1.0", prefs.numeralMode)} • کاملاً آفلاین",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("درباره آرشیو من (My Archive)") },
            text = {
                Text(
                    "آرشیو من یک سامانه جامع و کاملاً آفلاین برای مدیریت و بایگانی اطلاعات شخصی و کسب‌وکار است. تمامی اطلاعات، فایل‌ها و تراکنش‌های شما به صورت محلی در دستگاه ذخیره می‌شوند و بدون نیاز به اینترنت در دسترس هستند.\n\nنسخه برنامه: ۱.۰"
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("بستن") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (tag.isNotEmpty()) it.testTag(tag) else it }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun BackupScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val progress by viewModel.backupProgress.collectAsStateWithLifecycle()
    val statusMsg by viewModel.backupMessage.collectAsStateWithLifecycle()
    val lastSummary by viewModel.lastBackupSummary.collectAsStateWithLifecycle()

    var usePassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            val pwd = if (usePassword) password else null
            viewModel.createBackupToUri(uri, pwd) { res ->
                scope.launch {
                    if (res.isSuccess) {
                        snackbarHostState.showSnackbar("فایل پشتیبان با موفقیت ذخیره شد")
                    } else {
                        snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "خطا در پشتیبان‌گیری")
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = { ArchiveTopBar(title = "پشتیبان‌گیری کامل", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("محتوای بسته پشتیبان", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "این فایل شامل کل ساختار دسته‌ها، رکوردها، فیلدهای سفارشی، روابط بین رکوردها، تراکنش‌های مالی، برچسب‌ها، تنظیمات و تمام تصاویر و اسناد است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "تعداد دسته‌ها: ${PersianFormatter.formatInt(stats.totalCategories, prefs.numeralMode)} • رکوردها: ${
                            PersianFormatter.formatInt(stats.totalRecords, prefs.numeralMode)
                        } • پیوست‌ها: ${PersianFormatter.formatInt(stats.totalAttachments, prefs.numeralMode)} • تراکنش‌ها: ${
                            PersianFormatter.formatInt(stats.totalTransactions, prefs.numeralMode)
                        }",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("رمزگذاری فایل پشتیبان (AES-256)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "در صورت فعال‌سازی، داده‌ها و پیوست‌ها داخل ZIP با رمز شما قفل می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = usePassword, onCheckedChange = { usePassword = it })
                    }
                    if (usePassword) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                errorMsg = null
                            },
                            label = { Text("رمز عبور فایل پشتیبان") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorMsg = null
                            },
                            label = { Text("تکرار رمز عبور") },
                            visualTransformation = PasswordVisualTransformation(),
                            isError = errorMsg != null,
                            supportingText = errorMsg?.let { { Text(it) } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (isBusy) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(statusMsg, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            lastSummary?.let { summary ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("آخرین پشتیبان ایجادشده", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "تاریخ: ${JalaliCalendar.format(summary.createdAt, prefs.dateFormat, prefs.numeralMode, true)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "حجم فایل: ${PersianFormatter.formatFileSize(summary.fileSizeBytes, prefs.numeralMode)} • نسخه قالب: ${
                                PersianFormatter.formatInt(summary.formatVersion, prefs.numeralMode)
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Button(
                enabled = !isBusy,
                onClick = {
                    if (usePassword) {
                        if (password.length < 4) {
                            errorMsg = "رمز عبور باید حداقل ۴ کاراکتر باشد"
                            return@Button
                        }
                        if (password != confirmPassword) {
                            errorMsg = "رمز عبور و تکرار آن یکسان نیستند"
                            return@Button
                        }
                    }
                    val dateStamp = JalaliCalendar.fromMillis(System.currentTimeMillis())
                    val suggestedName = "MyArchive_Backup_${dateStamp.year}_${dateStamp.month}_${dateStamp.day}.zip"
                    createBackupLauncher.launch(suggestedName)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_backup_button")
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("انتخاب مسیر و ایجاد پشتیبان ZIP")
            }
        }
    }
}

@Composable
fun RestoreScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val progress by viewModel.backupProgress.collectAsStateWithLifecycle()
    val statusMsg by viewModel.backupMessage.collectAsStateWithLifecycle()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var needsPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var showConfirmReplace by remember { mutableStateOf(false) }
    var restoreMessage by remember { mutableStateOf<String?>(null) }

    fun inspectUri(uri: Uri, pwd: String?) {
        viewModel.inspectBackupUri(uri, pwd) { res ->
            when (res) {
                is BackupManager.InspectResult.Valid -> {
                    inspectedSummary = res.summary
                    needsPassword = false
                    inspectError = null
                }
                is BackupManager.InspectResult.NeedsPassword -> {
                    inspectedSummary = res.summary
                    needsPassword = true
                    inspectError = null
                }
                is BackupManager.InspectResult.Invalid -> {
                    inspectedSummary = null
                    inspectError = res.errorMessage
                }
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            password = ""
            restoreMessage = null
            inspectUri(uri, null)
        }
    }

    Scaffold(
        topBar = { ArchiveTopBar(title = "بازیابی از پشتیبان", onBack = onBack) }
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
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarningAmberContainer)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "بازیابی پشتیبان جایگزین اطلاعات فعلی خواهد شد. در صورت بروز خطا یا خرابی فایل، داده‌های فعلی دست‌نخورده باقی می‌مانند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            OutlinedButton(
                enabled = !isBusy,
                onClick = { openBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pick_backup_file_button")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("انتخاب فایل پشتیبان (ZIP)")
            }

            inspectError?.let { err ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            inspectedSummary?.let { summary ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("اطلاعات فایل پشتیبان", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "تاریخ ساخت: ${JalaliCalendar.format(summary.createdAt, prefs.dateFormat, prefs.numeralMode, true)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "حجم فایل: ${PersianFormatter.formatFileSize(summary.fileSizeBytes, prefs.numeralMode)} • نسخه: ${
                                PersianFormatter.formatInt(summary.formatVersion, prefs.numeralMode)
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "دسته‌ها: ${PersianFormatter.formatInt(summary.categoryCount, prefs.numeralMode)} • رکوردها: ${
                                PersianFormatter.formatInt(summary.recordCount, prefs.numeralMode)
                            } • پیوست‌ها: ${PersianFormatter.formatInt(summary.attachmentCount, prefs.numeralMode)} • تراکنش‌ها: ${
                                PersianFormatter.formatInt(summary.transactionCount, prefs.numeralMode)
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (summary.isEncrypted) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("رمز عبور فایل پشتیبان") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (needsPassword) {
                        Button(
                            onClick = { selectedUri?.let { inspectUri(it, password) } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("بررسی رمز عبور و اعتبارسنجی")
                        }
                    }
                }

                if (!needsPassword && inspectError == null) {
                    Button(
                        enabled = !isBusy,
                        onClick = { showConfirmReplace = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_restore_button")
                    ) {
                        Text("شروع بازیابی کامل")
                    }
                }
            }

            if (isBusy) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(statusMsg, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            restoreMessage?.let { msg ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                }
            }
        }
    }

    if (showConfirmReplace) {
        ConfirmationDialog(
            title = "جایگزینی اطلاعات فعلی",
            message = "آیا مطمئن هستید که می‌خواهید اطلاعات فعلی با فایل پشتیبان جایگزین شوند؟",
            confirmText = "بله، بازیابی شود",
            isDestructive = true,
            onConfirm = {
                showConfirmReplace = false
                val uri = selectedUri ?: return@ConfirmationDialog
                val pwd = if (inspectedSummary?.isEncrypted == true) password else null
                viewModel.restoreBackupFromUri(uri, pwd) { result ->
                    restoreMessage = when (result) {
                        is BackupManager.RestoreResult.Success ->
                            "بازیابی با موفقیت انجام شد! ${PersianFormatter.formatInt(result.verifiedAttachments, prefs.numeralMode)} پیوست تأیید شد."
                        is BackupManager.RestoreResult.Failure -> result.errorMessage
                    }
                }
            },
            onDismiss = { showConfirmReplace = false }
        )
    }
}

@Composable
fun SecuritySettingsScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val biometricSupported = remember(context) {
        val mgr = BiometricManager.from(context)
        mgr.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { ArchiveTopBar(title = "امنیت و حریم خصوصی", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("قفل پین برنامه", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (prefs.isPinEnabled) "فعال (۴ رقمی)" else "غیرفعال",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = prefs.isPinEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    pinInput = ""
                                    pinConfirm = ""
                                    pinError = null
                                    showPinDialog = true
                                } else {
                                    viewModel.disablePin()
                                }
                            }
                        )
                    }

                    if (prefs.isPinEnabled) {
                        OutlinedButton(
                            onClick = {
                                pinInput = ""
                                pinConfirm = ""
                                pinError = null
                                showPinDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تغییر رمز پین")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("باز کردن قفل با اثر انگشت / بیومتریک", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (biometricSupported) "در این دستگاه پشتیبانی می‌شود"
                                    else "سخت‌افزار بیومتریک در دسترس نیست",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.isBiometricEnabled,
                                enabled = biometricSupported,
                                onCheckedChange = { viewModel.setBiometricEnabled(it) }
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = "یادداشت امنیتی: رمز پین از دسترسی مستقیم به رابط کاربری برنامه محافظت می‌کند (و به تنهایی فایل پایگاه داده SQLite را رمزنگاری نمی‌کند). برای رمزنگاری کامل داده‌ها هنگام خروج فایل، از گزینه رمزگذاری AES-256 در بخش پشتیبان‌گیری استفاده کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تنظیم رمز پین ۴ رقمی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 4) pinInput = PersianFormatter.toEnglishDigits(it).filter(Char::isDigit)
                            pinError = null
                        },
                        label = { Text("رمز ۴ رقمی") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pinConfirm,
                        onValueChange = {
                            if (it.length <= 4) pinConfirm = PersianFormatter.toEnglishDigits(it).filter(Char::isDigit)
                            pinError = null
                        },
                        label = { Text("تکرار رمز ۴ رقمی") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pinError != null,
                        supportingText = pinError?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        pinInput.length != 4 -> pinError = "رمز باید دقیقاً ۴ رقم باشد"
                        pinInput != pinConfirm -> pinError = "رمز و تکرار آن یکسان نیستند"
                        else -> {
                            viewModel.setPin(pinInput)
                            showPinDialog = false
                        }
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun TrashScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val trashedRecords by viewModel.trashedRecords.collectAsStateWithLifecycle()
    val trashedTransactions by viewModel.trashedTransactions.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "سطل زباله",
                onBack = onBack,
                actions = {
                    if (trashedRecords.isNotEmpty() || trashedTransactions.isNotEmpty()) {
                        TextButton(onClick = { showEmptyConfirm = true }) {
                            Text("خالی کردن", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("رکوردها (${PersianFormatter.formatInt(trashedRecords.size, prefs.numeralMode)})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("تراکنش‌ها (${PersianFormatter.formatInt(trashedTransactions.size, prefs.numeralMode)})") }
                )
            }

            if (selectedTab == 0) {
                if (trashedRecords.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "رکوردی در سطل زباله نیست",
                        subtitle = "رکوردهایی که حذف می‌کنید ابتدا به این بخش منتقل می‌شوند."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(trashedRecords, key = { it.id }) { rec ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                        rec.deletedAt?.let {
                                            Text(
                                                "حذف‌شده در ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.restoreRecordFromTrash(rec.id) }) {
                                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "بازیابی", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { viewModel.deleteRecordPermanently(rec.id) }) {
                                        Icon(Icons.Rounded.DeleteForever, contentDescription = "حذف دائم", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (trashedTransactions.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "تراکنشی در سطل زباله نیست",
                        subtitle = "تراکنش‌های حذف‌شده تا پیش از حذف دائمی در اینجا قابل بازیابی هستند."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(trashedTransactions, key = { it.id }) { tx ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            PersianFormatter.formatCurrency(tx.amount, prefs.effectiveCurrencyLabel(), prefs.numeralMode),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.restoreTransactionFromTrash(tx.id) }) {
                                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "بازیابی", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { viewModel.deleteTransactionPermanently(tx.id) }) {
                                        Icon(Icons.Rounded.DeleteForever, contentDescription = "حذف دائم", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        ConfirmationDialog(
            title = "خالی کردن سطل زباله",
            message = "تمام موارد موجود در سطل زباله برای همیشه حذف خواهند شد و قابل بازیابی نیستند.",
            confirmText = "حذف دائمی همه",
            isDestructive = true,
            onConfirm = {
                showEmptyConfirm = false
                viewModel.emptyTrash()
            },
            onDismiss = { showEmptyConfirm = false }
        )
    }
}
