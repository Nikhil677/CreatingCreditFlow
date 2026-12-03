package com.example.creditflow.util

import com.example.creditflow.domain.model.DateRange
import com.example.creditflow.domain.model.DateRangePreset
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Locale-consistent date formatting and range utilities using DD MMM YYYY (e.g. 17 Nov 2026).
 * All business dates are represented as LocalDate epochDays to eliminate timezone drift.
 */
object DateFormatter {

    private val displayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    private val shortFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun formatEpochDay(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(displayFormatter)
    }

    fun formatShortEpochDay(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(shortFormatter)
    }

    fun epochDayToUtcMillis(epochDay: Long): Long {
        return LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    }

    fun utcMillisToEpochDay(utcMillis: Long): Long {
        return Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .toEpochDay()
    }

    fun resolvePresetRange(preset: DateRangePreset, todayEpochDay: Long = todayEpochDay()): DateRange {
        val today = LocalDate.ofEpochDay(todayEpochDay)
        return when (preset) {
            DateRangePreset.TODAY -> DateRange(
                startEpochDay = todayEpochDay,
                endEpochDay = todayEpochDay,
                preset = DateRangePreset.TODAY
            )
            DateRangePreset.LAST_7_DAYS -> DateRange(
                startEpochDay = today.minusDays(6).toEpochDay(),
                endEpochDay = todayEpochDay,
                preset = DateRangePreset.LAST_7_DAYS
            )
            DateRangePreset.LAST_30_DAYS -> DateRange(
                startEpochDay = today.minusDays(29).toEpochDay(),
                endEpochDay = todayEpochDay,
                preset = DateRangePreset.LAST_30_DAYS
            )
            DateRangePreset.THIS_MONTH -> {
                val ym = YearMonth.from(today)
                DateRange(
                    startEpochDay = ym.atDay(1).toEpochDay(),
                    endEpochDay = todayEpochDay,
                    preset = DateRangePreset.THIS_MONTH
                )
            }
            DateRangePreset.PREVIOUS_MONTH -> {
                val prev = YearMonth.from(today).minusMonths(1)
                DateRange(
                    startEpochDay = prev.atDay(1).toEpochDay(),
                    endEpochDay = prev.atEndOfMonth().toEpochDay(),
                    preset = DateRangePreset.PREVIOUS_MONTH
                )
            }
            DateRangePreset.CUSTOM -> DateRange(
                startEpochDay = today.minusDays(29).toEpochDay(),
                endEpochDay = todayEpochDay,
                preset = DateRangePreset.CUSTOM
            )
        }
    }

    fun formatReminderTime(hour24: Int, minute: Int): String {
        val normalizedHour = hour24.coerceIn(0, 23)
        val normalizedMin = minute.coerceIn(0, 59)
        val amPm = if (normalizedHour < 12) "AM" else "PM"
        val displayHour = when {
            normalizedHour == 0 -> 12
            normalizedHour > 12 -> normalizedHour - 12
            else -> normalizedHour
        }
        return "$displayHour:${normalizedMin.toString().padStart(2, '0')} $amPm"
    }
}
