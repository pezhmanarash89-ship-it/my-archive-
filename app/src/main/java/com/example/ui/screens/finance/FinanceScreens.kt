package com.example.ui.screens.finance

import androidx.compose.foundation.background
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PeriodFinancialSummary
import com.example.domain.model.TransactionType
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.TransactionCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenContainer
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter

@Composable
fun FinanceDashboardScreen(
    viewModel: ArchiveViewModel,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenTransactionList: (String?) -> Unit,
    onOpenTransactionDetail: (Long) -> Unit
) {
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val totalIncome by viewModel.totalIncome.collectAsStateWithLifecycle()
    val totalExpense by viewModel.totalExpense.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var summaryTab by remember { mutableIntStateOf(0) } // 0 = Monthly, 1 = Yearly
    val netBalance = totalIncome - totalExpense

    val monthlySummaries = remember(transactions, prefs.numeralMode) {
        transactions.groupBy { JalaliCalendar.yearMonthKey(it.transactionDate) }
            .entries
            .sortedByDescending { it.key }
            .map { (key, list) ->
                val sample = list.first().transactionDate
                val inc = list.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
                val exp = list.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
                PeriodFinancialSummary(key, JalaliCalendar.yearMonthLabel(sample, prefs.numeralMode), inc, exp)
            }
    }

    val yearlySummaries = remember(transactions, prefs.numeralMode) {
        transactions.groupBy { JalaliCalendar.yearKey(it.transactionDate) }
            .entries
            .sortedByDescending { it.key }
            .map { (key, list) ->
                val sample = list.first().transactionDate
                val inc = list.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
                val exp = list.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
                PeriodFinancialSummary(key, JalaliCalendar.yearLabel(sample, prefs.numeralMode), inc, exp)
            }
    }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "مدیریت مالی",
                actions = {
                    TextButton(onClick = { onOpenTransactionList(null) }) {
                        Text("همه تراکنش‌ها")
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
            // Balance Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "تراز خالص کل",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = PersianFormatter.formatCurrency(
                                netBalance,
                                prefs.effectiveCurrencyLabel(),
                                prefs.numeralMode
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (netBalance >= 0) IncomeGreen else ExpenseRed,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenTransactionList(TransactionType.INCOME.name) },
                                shape = RoundedCornerShape(14.dp),
                                color = IncomeGreenContainer
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("مجموع درآمد", style = MaterialTheme.typography.labelMedium, color = IncomeGreen)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = PersianFormatter.formatCurrency(
                                            totalIncome,
                                            prefs.effectiveCurrencyLabel(),
                                            prefs.numeralMode
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IncomeGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenTransactionList(TransactionType.EXPENSE.name) },
                                shape = RoundedCornerShape(14.dp),
                                color = ExpenseRedContainer
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("مجموع هزینه‌ها", style = MaterialTheme.typography.labelMedium, color = ExpenseRed)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = PersianFormatter.formatCurrency(
                                            totalExpense,
                                            prefs.effectiveCurrencyLabel(),
                                            prefs.numeralMode
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ExpenseRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddIncome,
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("finance_add_income_button")
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت درآمد")
                    }
                    Button(
                        onClick = onAddExpense,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("finance_add_expense_button")
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت هزینه")
                    }
                }
            }

            // Monthly / Yearly Summaries
            if (transactions.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            TabRow(selectedTabIndex = summaryTab) {
                                Tab(
                                    selected = summaryTab == 0,
                                    onClick = { summaryTab = 0 },
                                    text = { Text("خلاصه ماهانه") }
                                )
                                Tab(
                                    selected = summaryTab == 1,
                                    onClick = { summaryTab = 1 },
                                    text = { Text("خلاصه سالانه") }
                                )
                            }
                            val itemsToShow = if (summaryTab == 0) monthlySummaries else yearlySummaries
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsToShow.take(6).forEach { summary ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(summary.periodLabel, style = MaterialTheme.typography.titleSmall)
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "تراز: ${
                                                    PersianFormatter.formatCurrency(
                                                        summary.netBalance,
                                                        prefs.effectiveCurrencyLabel(),
                                                        prefs.numeralMode
                                                    )
                                                }",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (summary.netBalance >= 0) IncomeGreen else ExpenseRed
                                            )
                                            Text(
                                                text = "+${PersianFormatter.formatLongGrouped(summary.totalIncome, prefs.numeralMode)} / -${
                                                    PersianFormatter.formatLongGrouped(summary.totalExpense, prefs.numeralMode)
                                                }",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("آخرین تراکنش‌ها", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onOpenTransactionList(null) }) {
                        Text("مشاهده همه")
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "تراکنش مالی ثبت نشده است",
                        subtitle = "درآمدها و هزینه‌های خود را ثبت کنید تا گزارش دقیق ماهانه و سالانه محاسبه شود."
                    )
                }
            } else {
                items(transactions.take(8), key = { it.id }) { tx ->
                    TransactionCard(
                        transaction = tx,
                        prefs = prefs,
                        onClick = { onOpenTransactionDetail(tx.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionListScreen(
    initialType: String?,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit
) {
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var dateFrom by remember { mutableStateOf<Long?>(null) }
    var dateTo by remember { mutableStateOf<Long?>(null) }
    var pickingDateFrom by remember { mutableStateOf(false) }
    var pickingDateTo by remember { mutableStateOf(false) }

    val availableCategories = remember(transactions) {
        transactions.map { it.financialCategory }.distinct().sorted()
    }

    val filtered = remember(transactions, searchQuery, selectedType, selectedCategory, dateFrom, dateTo) {
        transactions.filter { tx ->
            val matchQ = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.description.contains(searchQuery, ignoreCase = true) ||
                tx.financialCategory.contains(searchQuery, ignoreCase = true)
            val matchType = selectedType == null || tx.type == selectedType
            val matchCat = selectedCategory == null || tx.financialCategory == selectedCategory
            val matchFrom = dateFrom == null || tx.transactionDate >= dateFrom!!
            val matchTo = dateTo == null || tx.transactionDate <= dateTo!!
            matchQ && matchType && matchCat && matchFrom && matchTo
        }
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "لیست تراکنش‌ها",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onAddIncome) { Text("+ درآمد", color = IncomeGreen) }
                    TextButton(onClick = onAddExpense) { Text("- هزینه", color = ExpenseRed) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("جستجو در تراکنش‌ها") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "پاک کردن")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("همه") }
                )
                FilterChip(
                    selected = selectedType == TransactionType.INCOME.name,
                    onClick = { selectedType = TransactionType.INCOME.name },
                    label = { Text("درآمد") }
                )
                FilterChip(
                    selected = selectedType == TransactionType.EXPENSE.name,
                    onClick = { selectedType = TransactionType.EXPENSE.name },
                    label = { Text("هزینه") }
                )
                FilterChip(
                    selected = dateFrom != null,
                    onClick = { pickingDateFrom = true },
                    label = {
                        Text(dateFrom?.let { "از ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}" } ?: "از تاریخ")
                    },
                    trailingIcon = if (dateFrom != null) {
                        { Icon(Icons.Rounded.Clear, null, modifier = Modifier.clickable { dateFrom = null }) }
                    } else null
                )
                FilterChip(
                    selected = dateTo != null,
                    onClick = { pickingDateTo = true },
                    label = {
                        Text(dateTo?.let { "تا ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}" } ?: "تا تاریخ")
                    },
                    trailingIcon = if (dateTo != null) {
                        { Icon(Icons.Rounded.Clear, null, modifier = Modifier.clickable { dateTo = null }) }
                    } else null
                )
            }

            if (availableCategories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("همه دسته‌های مالی") }
                    )
                    availableCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "درآمد: ${PersianFormatter.formatCurrency(filteredIncome, prefs.effectiveCurrencyLabel(), prefs.numeralMode)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IncomeGreen
                    )
                    Text(
                        text = "هزینه: ${PersianFormatter.formatCurrency(filteredExpense, prefs.effectiveCurrencyLabel(), prefs.numeralMode)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ExpenseRed
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "تراکنشی با این فیلتر یافت نشد",
                    subtitle = "فیلترها را تغییر دهید یا تراکنش جدیدی ثبت کنید."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.id }) { tx ->
                        TransactionCard(
                            transaction = tx,
                            prefs = prefs,
                            onClick = { onOpenDetail(tx.id) }
                        )
                    }
                }
            }
        }
    }

    if (pickingDateFrom) {
        JalaliDatePickerDialog(
            initialMillis = dateFrom ?: System.currentTimeMillis(),
            numeralMode = prefs.numeralMode,
            onDateSelected = {
                dateFrom = it - 43_200_000L
                pickingDateFrom = false
            },
            onDismiss = { pickingDateFrom = false }
        )
    }
    if (pickingDateTo) {
        JalaliDatePickerDialog(
            initialMillis = dateTo ?: System.currentTimeMillis(),
            numeralMode = prefs.numeralMode,
            onDateSelected = {
                dateTo = it + 43_200_000L
                pickingDateTo = false
            },
            onDismiss = { pickingDateTo = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionFormScreen(
    editingTransactionId: Long?,
    initialType: TransactionType,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val allRecords by viewModel.allActiveRecords.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val existingAttachments by remember(editingTransactionId) {
        if (editingTransactionId != null) viewModel.observeAttachmentsForTransaction(editingTransactionId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val isEditing = editingTransactionId != null
    var txType by remember(initialType) { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var financialCategory by remember(initialType) {
        mutableStateOf(if (initialType == TransactionType.INCOME) "حقوق و درآمد" else "خرید و هزینه")
    }
    var paymentMethod by remember { mutableStateOf("کارت بانکی") }
    var linkedRecordIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingAttachments by remember { mutableStateOf<List<com.example.ui.components.PendingAttachment>>(emptyList()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showRecordPicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var initialized by remember { mutableStateOf(false) }
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(editingTransactionId) {
        if (editingTransactionId != null && !initialized) {
            val existing = viewModel.observeTransaction(editingTransactionId).firstOrNull()
            if (existing != null) {
                txType = TransactionType.fromString(existing.type)
                title = existing.title
                description = existing.description
                amountInput = existing.amount.toString()
                dateMillis = existing.transactionDate
                financialCategory = existing.financialCategory
                paymentMethod = existing.paymentMethod
            }
            val linked = viewModel.observeLinkedRecordsForTransaction(editingTransactionId).firstOrNull()
            linkedRecordIds = linked?.map { it.id }?.toSet() ?: emptySet()
            initialized = true
        }
    }

    val presetCategories = if (txType == TransactionType.INCOME) {
        listOf("حقوق و درآمد", "فروش", "پروژه", "سود و سرمایه‌گذاری", "بازگشت وجه", "سایر")
    } else {
        listOf("خرید و هزینه", "تعمیرات و نگهداری", "سوخت و حمل‌ونقل", "قبوض و اشتراک", "خوراک", "درمان", "سایر")
    }
    val paymentMethods = listOf("کارت بانکی", "نقد", "انتقال وجه", "چک", "سایر")

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = when {
                    isEditing -> "ویرایش تراکنش"
                    txType == TransactionType.INCOME -> "ثبت درآمد جدید"
                    else -> "ثبت هزینه جدید"
                },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = txType == TransactionType.INCOME,
                    onClick = { txType = TransactionType.INCOME },
                    label = { Text("درآمد") }
                )
                FilterChip(
                    selected = txType == TransactionType.EXPENSE,
                    onClick = { txType = TransactionType.EXPENSE },
                    label = { Text("هزینه") }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = { Text("عنوان تراکنش *") },
                isError = errorMsg != null,
                supportingText = errorMsg?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("transaction_title_input")
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = PersianFormatter.toEnglishDigits(it)
                    errorMsg = null
                },
                label = { Text("مبلغ (${prefs.effectiveCurrencyLabel()}) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("transaction_amount_input")
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("تاریخ تراکنش", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(JalaliCalendar.format(dateMillis, prefs.dateFormat, prefs.numeralMode), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            Text("دسته‌بندی مالی", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetCategories.forEach { cat ->
                    FilterChip(
                        selected = financialCategory == cat,
                        onClick = { financialCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
            OutlinedTextField(
                value = financialCategory,
                onValueChange = { financialCategory = it },
                label = { Text("نام دسته مالی دلخواه") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("روش پرداخت", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                paymentMethods.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("توضیحات (اختیاری)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            // Link Records
            OutlinedButton(
                onClick = { showRecordPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddLink, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (linkedRecordIds.isEmpty()) "اتصال به رکوردهای بایگانی (اختیاری)"
                    else "${PersianFormatter.formatInt(linkedRecordIds.size, prefs.numeralMode)} رکورد متصل شده"
                )
            }

            com.example.ui.components.AttachmentPickerCard(
                title = "تصویر فاکتور / پیوست مالی",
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

            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val parsedAmount = PersianFormatter.parseLongInput(amountInput)
                    when {
                        trimmedTitle.isEmpty() -> errorMsg = "عنوان تراکنش الزامی است"
                        parsedAmount == null || parsedAmount <= 0L -> errorMsg = "مبلغ معتبر بزرگ‌تر از صفر وارد کنید"
                        else -> {
                            viewModel.saveTransaction(
                                transactionId = editingTransactionId,
                                title = trimmedTitle,
                                description = description,
                                amount = parsedAmount,
                                type = txType,
                                transactionDate = dateMillis,
                                financialCategory = financialCategory,
                                paymentMethod = paymentMethod,
                                linkedRecordIds = linkedRecordIds,
                                pendingAttachments = pendingAttachments
                            ) { savedId ->
                                onSaved(savedId)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isEditing) "ذخیره تغییرات" else "ثبت تراکنش")
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialMillis = dateMillis,
            numeralMode = prefs.numeralMode,
            onDateSelected = {
                dateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showRecordPicker) {
        AlertDialog(
            onDismissRequest = { showRecordPicker = false },
            title = { Text("اتصال تراکنش به رکوردها") },
            text = {
                if (allRecords.isEmpty()) {
                    Text("رکوردی برای اتصال وجود ندارد.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(allRecords, key = { it.id }) { rec ->
                            val checked = rec.id in linkedRecordIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        linkedRecordIds = if (checked) linkedRecordIds - rec.id else linkedRecordIds + rec.id
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        linkedRecordIds = if (checked) linkedRecordIds - rec.id else linkedRecordIds + rec.id
                                    }
                                )
                                Text(rec.title, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecordPicker = false }) { Text("تأیید") }
            }
        )
    }
}

@Composable
fun TransactionDetailScreen(
    transactionId: Long,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenAttachmentGallery: (Long) -> Unit
) {
    val tx by viewModel.observeTransaction(transactionId).collectAsStateWithLifecycle(initialValue = null)
    val linkedRecords by viewModel.observeLinkedRecordsForTransaction(transactionId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val attachments by viewModel.observeAttachmentsForTransaction(transactionId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = "جزئیات تراکنش",
                onBack = onBack,
                actions = {
                    if (tx != null) {
                        IconButton(onClick = { onEdit(transactionId) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "ویرایش")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        val current = tx
        if (current == null) {
            EmptyStateView(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "تراکنش یافت نشد",
                subtitle = "این تراکنش ممکن است حذف شده باشد.",
                modifier = Modifier.padding(padding)
            )
            return@Scaffold
        }

        val isIncome = current.type == TransactionType.INCOME.name
        val accent = if (isIncome) IncomeGreen else ExpenseRed

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isIncome) IncomeGreenContainer else ExpenseRedContainer
                        ) {
                            Text(
                                text = if (isIncome) "درآمد" else "هزینه",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(current.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = PersianFormatter.formatCurrency(
                                current.amount,
                                prefs.effectiveCurrencyLabel(),
                                prefs.numeralMode
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        if (current.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(current.description, style = MaterialTheme.typography.bodyLarge)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        TxMetaRow("تاریخ:", JalaliCalendar.format(current.transactionDate, prefs.dateFormat, prefs.numeralMode))
                        TxMetaRow("دسته مالی:", current.financialCategory)
                        TxMetaRow("روش پرداخت:", current.paymentMethod)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { onOpenAttachmentGallery(transactionId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("پیوست‌ها و فاکتورها (${PersianFormatter.formatInt(attachments.size, prefs.numeralMode)})")
                }
            }

            if (linkedRecords.isNotEmpty()) {
                item {
                    Text("رکوردهای مرتبط", style = MaterialTheme.typography.titleSmall)
                }
                items(linkedRecords, key = { it.id }) { rec ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenRecord(rec.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall)
                            if (rec.description.isNotBlank()) {
                                Text(
                                    rec.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "انتقال به سطل زباله",
            message = "آیا از انتقال این تراکنش به سطل زباله اطمینان دارید؟",
            confirmText = "انتقال به سطل زباله",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.softDeleteTransaction(transactionId) { onBack() }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun TxMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
