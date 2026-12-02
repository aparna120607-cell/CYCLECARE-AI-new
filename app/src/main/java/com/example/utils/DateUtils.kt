package com.example.utils

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object DateUtils {
    private val mediumFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    private val shortMonthDayFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault())

    fun formatMedium(date: LocalDate): String = date.format(mediumFormatter)

    fun formatShortMonthDay(date: LocalDate): String = date.format(shortMonthDayFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun formatShortMonthYear(yearMonth: YearMonth): String = yearMonth.format(shortMonthYearFormatter)

    fun formatTime24ToDisplay(hhMm: String): String {
        return runCatching {
            val parts = hhMm.split(":")
            val time = LocalTime.of(parts[0].toInt(), parts[1].toInt())
            time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        }.getOrDefault(hhMm)
    }

    fun greetingForHour(hour: Int = LocalTime.now().hour): String {
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Peaceful night"
        }
    }
}
