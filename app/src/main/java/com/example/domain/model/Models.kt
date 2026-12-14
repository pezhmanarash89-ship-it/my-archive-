package com.example.domain.model

import com.example.ui.theme.ThemeMode

enum class CustomFieldType(val persianLabel: String) {
    SHORT_TEXT("متن کوتاه"),
    LONG_TEXT("متن بلند"),
    INTEGER("عدد صحیح"),
    DECIMAL("عدد اعشاری"),
    CURRENCY("مبلغ"),
    DATE("تاریخ"),
    BOOLEAN("بله / خیر"),
    SINGLE_CHOICE("انتخاب تکی"),
    MULTI_CHOICE("چندانتخابی");

    companion object {
        fun fromString(value: String): CustomFieldType =
            entries.firstOrNull { it.name == value } ?: SHORT_TEXT
    }
}

enum class AttachmentType(val persianLabel: String) {
    IMAGE("تصویر"),
    DOCUMENT("سند");

    companion object {
        fun fromString(value: String): AttachmentType =
            entries.firstOrNull { it.name == value } ?: DOCUMENT
    }
}

enum class TransactionType(val persianLabel: String) {
    INCOME("درآمد"),
    EXPENSE("هزینه");

    companion object {
        fun fromString(value: String): TransactionType =
            entries.firstOrNull { it.name == value } ?: EXPENSE
    }
}

enum class CurrencyUnit(val persianLabel: String, val symbol: String) {
    TOMAN("تومان", "تومان"),
    RIAL("ریال", "ریال"),
    CUSTOM("واحد دلخواه", "");

    companion object {
        fun fromString(value: String): CurrencyUnit =
            entries.firstOrNull { it.name == value } ?: TOMAN
    }
}

enum class NumeralMode(val persianLabel: String) {
    PERSIAN("اعداد فارسی (۱۲۳)"),
    ENGLISH("اعداد انگلیسی (123)");

    companion object {
        fun fromString(value: String): NumeralMode =
            entries.firstOrNull { it.name == value } ?: PERSIAN
    }
}

enum class PersianDateFormat(val persianLabel: String) {
    NUMERIC("عددی (۱۴۰۵/۰۹/۲۳)"),
    LONG("حروفی (۲۳ آذر ۱۴۰۵)"),
    FULL_WITH_WEEKDAY("کامل با روز هفته");

    companion object {
        fun fromString(value: String): PersianDateFormat =
            entries.firstOrNull { it.name == value } ?: LONG
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dateFormat: PersianDateFormat = PersianDateFormat.LONG,
    val numeralMode: NumeralMode = NumeralMode.PERSIAN,
    val currencyUnit: CurrencyUnit = CurrencyUnit.TOMAN,
    val customCurrencyLabel: String = "",
    val isPinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val isBiometricEnabled: Boolean = false
) {
    fun effectiveCurrencyLabel(): String = when (currencyUnit) {
        CurrencyUnit.TOMAN -> "تومان"
        CurrencyUnit.RIAL -> "ریال"
        CurrencyUnit.CUSTOM -> customCurrencyLabel.ifBlank { "واحد" }
    }
}

data class DashboardStats(
    val totalCategories: Int = 0,
    val totalRecords: Int = 0,
    val totalAttachments: Int = 0,
    val totalTransactions: Int = 0,
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L
)

data class CategoryBreadcrumb(
    val id: Long,
    val name: String
)

enum class CategoryDeleteAction {
    MOVE_TO_PARENT,
    MOVE_TO_ROOT,
    ARCHIVE_INSTEAD
}

data class PeriodFinancialSummary(
    val periodKey: String,
    val periodLabel: String,
    val totalIncome: Long,
    val totalExpense: Long
) {
    val netBalance: Long get() = totalIncome - totalExpense
}

data class SearchFilter(
    val query: String = "",
    val categoryId: Long? = null,
    val tagId: Long? = null,
    val dateFromMillis: Long? = null,
    val dateToMillis: Long? = null,
    val minAmount: Long? = null,
    val maxAmount: Long? = null,
    val includeRecords: Boolean = true,
    val includeTransactions: Boolean = true,
    val includeArchived: Boolean = false
)

sealed class SearchResultItem {
    data class RecordMatch(
        val recordId: Long,
        val title: String,
        val subtitle: String,
        val categoryName: String,
        val monetaryAmount: Long?,
        val updatedAt: Long,
        val matchedIn: String
    ) : SearchResultItem()

    data class TransactionMatch(
        val transactionId: Long,
        val title: String,
        val subtitle: String,
        val amount: Long,
        val type: TransactionType,
        val financialCategory: String,
        val transactionDate: Long
    ) : SearchResultItem()
}

data class BackupSummary(
    val formatVersion: Int,
    val createdAt: Long,
    val categoryCount: Int,
    val recordCount: Int,
    val attachmentCount: Int,
    val transactionCount: Int,
    val tagCount: Int,
    val isEncrypted: Boolean,
    val fileSizeBytes: Long
)
