package com.example.util

import com.example.domain.model.NumeralMode
import com.example.domain.model.PersianDateFormat
import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    val monthName: String get() = JalaliCalendar.monthNames.getOrElse(month - 1) { "" }
}

object JalaliCalendar {
    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val weekDayNames = listOf(
        "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"
    )

    fun fromMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toMillis(
        jy: Int,
        jm: Int,
        jd: Int,
        hour: Int = 12,
        minute: Int = 0,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        return Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jyInput: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy = jyInput + 1595
        var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val (gy1, gm1, gd1) = jalaliToGregorian(jy, 12, 29)
        val (gy2, gm2, gd2) = jalaliToGregorian(jy + 1, 1, 1)
        val cal1 = Calendar.getInstance().apply { set(gy1, gm1 - 1, gd1, 12, 0, 0) }
        val cal2 = Calendar.getInstance().apply { set(gy2, gm2 - 1, gd2, 12, 0, 0) }
        val diffDays = ((cal2.timeInMillis - cal1.timeInMillis) / 86_400_000L).toInt()
        return diffDays == 2
    }

    fun monthLength(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        jm == 12 -> if (isJalaliLeapYear(jy)) 30 else 29
        else -> 30
    }

    fun format(
        millis: Long,
        dateFormat: PersianDateFormat,
        numeralMode: NumeralMode,
        includeTime: Boolean = false
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val j = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val base = when (dateFormat) {
            PersianDateFormat.NUMERIC -> {
                val m = j.month.toString().padStart(2, '0')
                val d = j.day.toString().padStart(2, '0')
                "${j.year}/$m/$d"
            }
            PersianDateFormat.LONG -> "${j.day} ${j.monthName} ${j.year}"
            PersianDateFormat.FULL_WITH_WEEKDAY -> {
                val dow = cal.get(Calendar.DAY_OF_WEEK) // Sunday = 1 .. Saturday = 7
                val name = weekDayNames.getOrElse(dow - 1) { "" }
                "$name ${j.day} ${j.monthName} ${j.year}"
            }
        }
        val withTime = if (includeTime) {
            val h = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
            val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
            "$base - $h:$min"
        } else base
        return PersianFormatter.formatDigits(withTime, numeralMode)
    }

    fun yearMonthKey(millis: Long): String {
        val j = fromMillis(millis)
        return "${j.year}-${j.month.toString().padStart(2, '0')}"
    }

    fun yearMonthLabel(millis: Long, numeralMode: NumeralMode): String {
        val j = fromMillis(millis)
        return PersianFormatter.formatDigits("${j.monthName} ${j.year}", numeralMode)
    }

    fun yearKey(millis: Long): String = fromMillis(millis).year.toString()

    fun yearLabel(millis: Long, numeralMode: NumeralMode): String =
        PersianFormatter.formatDigits("سال ${fromMillis(millis).year}", numeralMode)
}
