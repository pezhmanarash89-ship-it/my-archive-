package com.example.util

import com.example.domain.model.NumeralMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object PersianFormatter {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                ch in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDigits(input: String, numeralMode: NumeralMode): String = when (numeralMode) {
        NumeralMode.PERSIAN -> toPersianDigits(input)
        NumeralMode.ENGLISH -> toEnglishDigits(input)
    }

    fun formatInt(value: Int, numeralMode: NumeralMode): String =
        formatDigits(value.toString(), numeralMode)

    fun formatLongGrouped(value: Long, numeralMode: NumeralMode): String {
        val absVal = kotlin.math.abs(value)
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = '٬'
        }
        val formatted = DecimalFormat("#,###", symbols).format(absVal)
        val signed = if (value < 0) "-$formatted" else formatted
        return formatDigits(signed, numeralMode)
    }

    fun formatCurrency(amount: Long, currencyLabel: String, numeralMode: NumeralMode): String {
        val grouped = formatLongGrouped(amount, numeralMode)
        return "$grouped $currencyLabel"
    }

    fun formatFileSize(bytes: Long, numeralMode: NumeralMode): String {
        val text = when {
            bytes < 1024L -> "$bytes بایت"
            bytes < 1024L * 1024L -> "${String.format(Locale.US, "%.1f", bytes / 1024.0)} کیلوبایت"
            else -> "${String.format(Locale.US, "%.2f", bytes / (1024.0 * 1024.0))} مگابایت"
        }
        return formatDigits(text, numeralMode)
    }

    fun parseLongInput(input: String): Long? {
        val normalized = toEnglishDigits(input)
            .replace(",", "")
            .replace("٬", "")
            .replace(" ", "")
            .trim()
        if (normalized.isEmpty()) return null
        return normalized.toLongOrNull()
    }
}
