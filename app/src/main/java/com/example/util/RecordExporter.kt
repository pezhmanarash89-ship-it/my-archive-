package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.CustomFieldDefinitionEntity
import com.example.data.local.entity.CustomFieldValueEntity
import com.example.data.local.entity.RecordEntity
import com.example.data.local.entity.TagEntity
import com.example.domain.model.AppPreferences
import com.example.domain.model.CustomFieldType
import java.io.File

object RecordExporter {

    fun openAttachment(context: Context, file: File, mimeType: String): Boolean {
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "باز کردن فایل با"))
            true
        }.getOrDefault(false)
    }

    fun shareRecordSummary(
        context: Context,
        record: RecordEntity,
        categoryPath: String,
        definitions: List<CustomFieldDefinitionEntity>,
        values: List<CustomFieldValueEntity>,
        tags: List<TagEntity>,
        attachments: List<AttachmentEntity>,
        prefs: AppPreferences
    ) {
        val valuesMap = values.associateBy { it.fieldDefinitionId }
        val sb = StringBuilder()
        sb.appendLine("عنوان: ${record.title}")
        sb.appendLine("دسته‌بندی: $categoryPath")
        sb.appendLine("تاریخ ایجاد: ${JalaliCalendar.format(record.createdAt, prefs.dateFormat, prefs.numeralMode, true)}")
        record.eventDate?.let {
            sb.appendLine("تاریخ رویداد: ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}")
        }
        record.monetaryAmount?.let {
            sb.appendLine("مبلغ: ${PersianFormatter.formatCurrency(it, prefs.effectiveCurrencyLabel(), prefs.numeralMode)}")
        }
        if (record.description.isNotBlank()) {
            sb.appendLine("توضیحات:\n${record.description}")
        }
        if (definitions.isNotEmpty()) {
            sb.appendLine("\nفیلدهای اختصاصی:")
            definitions.forEach { def ->
                val raw = valuesMap[def.id]?.value ?: ""
                if (raw.isNotBlank()) {
                    val formatted = formatFieldValueForDisplay(def, raw, prefs)
                    sb.appendLine("• ${def.name}: $formatted")
                }
            }
        }
        if (tags.isNotEmpty()) {
            sb.appendLine("\nبرچسب‌ها: ${tags.joinToString("، ") { it.name }}")
        }
        if (attachments.isNotEmpty()) {
            sb.appendLine("\nتعداد پیوست‌ها: ${PersianFormatter.formatInt(attachments.size, prefs.numeralMode)}")
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, record.title)
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری رکورد"))
    }

    fun exportRecordToFile(
        context: Context,
        record: RecordEntity,
        categoryPath: String,
        definitions: List<CustomFieldDefinitionEntity>,
        values: List<CustomFieldValueEntity>,
        tags: List<TagEntity>,
        prefs: AppPreferences
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeTitle = record.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(30).ifBlank { "record" }
        val file = File(exportDir, "${safeTitle}_${record.id}.txt")
        val valuesMap = values.associateBy { it.fieldDefinitionId }
        val sb = StringBuilder()
        sb.appendLine("=== خروجی رکورد آرشیو من ===")
        sb.appendLine("عنوان: ${record.title}")
        sb.appendLine("مسیر دسته‌بندی: $categoryPath")
        sb.appendLine("تاریخ ثبت: ${JalaliCalendar.format(record.createdAt, prefs.dateFormat, prefs.numeralMode, true)}")
        sb.appendLine("آخرین ویرایش: ${JalaliCalendar.format(record.updatedAt, prefs.dateFormat, prefs.numeralMode, true)}")
        record.eventDate?.let {
            sb.appendLine("تاریخ رویداد: ${JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)}")
        }
        record.monetaryAmount?.let {
            sb.appendLine("مبلغ: ${PersianFormatter.formatCurrency(it, prefs.effectiveCurrencyLabel(), prefs.numeralMode)}")
        }
        if (record.description.isNotBlank()) {
            sb.appendLine("توضیحات:\n${record.description}")
        }
        definitions.forEach { def ->
            val raw = valuesMap[def.id]?.value ?: ""
            if (raw.isNotBlank()) {
                sb.appendLine("${def.name}: ${formatFieldValueForDisplay(def, raw, prefs)}")
            }
        }
        if (tags.isNotEmpty()) {
            sb.appendLine("برچسب‌ها: ${tags.joinToString("، ") { it.name }}")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun formatFieldValueForDisplay(
        def: CustomFieldDefinitionEntity,
        rawValue: String,
        prefs: AppPreferences
    ): String {
        if (rawValue.isBlank()) return "—"
        return when (CustomFieldType.fromString(def.fieldType)) {
            CustomFieldType.BOOLEAN -> if (rawValue == "true") "بله" else "خیر"
            CustomFieldType.DATE -> rawValue.toLongOrNull()?.let {
                JalaliCalendar.format(it, prefs.dateFormat, prefs.numeralMode)
            } ?: PersianFormatter.formatDigits(rawValue, prefs.numeralMode)
            CustomFieldType.CURRENCY -> rawValue.toLongOrNull()?.let {
                PersianFormatter.formatCurrency(it, prefs.effectiveCurrencyLabel(), prefs.numeralMode)
            } ?: PersianFormatter.formatDigits(rawValue, prefs.numeralMode)
            CustomFieldType.MULTI_CHOICE -> {
                runCatching {
                    val arr = org.json.JSONArray(rawValue)
                    List(arr.length()) { arr.getString(it) }.joinToString("، ")
                }.getOrDefault(rawValue)
            }
            CustomFieldType.INTEGER, CustomFieldType.DECIMAL ->
                PersianFormatter.formatDigits(rawValue, prefs.numeralMode)
            else -> rawValue
        }
    }
}
