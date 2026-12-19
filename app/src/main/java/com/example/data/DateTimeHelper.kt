package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeHelper {
    private val localeId = Locale.forLanguageTag("id-ID")

    fun todayDateKey(): String = formatDateKey(Date())

    fun currentMonthKey(): String = formatMonthKey(Date())

    fun currentTimeHHmmss(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    fun currentTimeHHmm(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

    fun formatDateKey(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun formatMonthKey(date: Date): String = SimpleDateFormat("yyyy-MM", Locale.US).format(date)

    fun parseDateKey(dateKey: String): Date? = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(dateKey)
    } catch (_: Exception) {
        null
    }

    fun formatDisplayDate(dateKey: String): String {
        val date = parseDateKey(dateKey) ?: return dateKey
        return SimpleDateFormat("EEEE, d MMMM yyyy", localeId).format(date)
    }

    fun formatShortDate(dateKey: String): String {
        val date = parseDateKey(dateKey) ?: return dateKey
        return SimpleDateFormat("d MMM yyyy", localeId).format(date)
    }

    fun formatDisplayMonth(monthKey: String): String {
        val date = try {
            SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }.parse(monthKey)
        } catch (_: Exception) {
            null
        } ?: return monthKey
        return SimpleDateFormat("MMMM yyyy", localeId).format(date)
    }

    fun daysInMonth(monthKey: String): Int {
        val date = try {
            SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }.parse(monthKey)
        } catch (_: Exception) {
            null
        } ?: return 31
        val cal = Calendar.getInstance()
        cal.time = date
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun formatIndonesianLongDate(dateKey: String): String {
        val date = parseDateKey(dateKey) ?: return dateKey
        return SimpleDateFormat("d MMMM yyyy", localeId).format(date)
    }

    fun lastDayDateKeyOfMonth(monthKey: String): String {
        val maxDay = daysInMonth(monthKey)
        return "$monthKey-${maxDay.toString().padStart(2, '0')}"
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.time = parseDateKey(dateKey) ?: Date()
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatDateKey(cal.time)
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = try {
            SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }.parse(monthKey)
        } catch (_: Exception) {
            null
        }
        cal.time = parsed ?: Date()
        cal.add(Calendar.MONTH, deltaMonths)
        return formatMonthKey(cal.time)
    }

    fun isLate(timeHHmmss: String, cutoffHHmm: String): Boolean {
        val scanMinutes = parseHHmmToMinutes(timeHHmmss.take(5)) ?: return false
        val cutoffMinutes = parseHHmmToMinutes(cutoffHHmm) ?: return false
        return scanMinutes > cutoffMinutes
    }

    fun isValidHHmm(value: String): Boolean =
        Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(value)

    fun formatShortTime(timeHHmmss: String): String =
        if (timeHHmmss.length >= 5) timeHHmmss.take(5) else "--:--"

    private fun parseHHmmToMinutes(value: String): Int? {
        val parts = value.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun greetingByHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    fun sanitizeIdPart(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "id" }

    val availableClasses: List<String> = listOf(
        "Kelas 1",
        "Kelas 2",
        "Kelas 3",
        "Kelas 4",
        "Kelas 5",
        "Kelas 6"
    )
}
