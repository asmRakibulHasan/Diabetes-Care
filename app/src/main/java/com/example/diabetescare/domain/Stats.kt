package com.example.diabetescare.domain

import com.example.diabetescare.data.model.GlucoseReading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** History ranges. 7 days are charted as daily averages, longer ranges as weekly averages. */
enum class HistoryRange(val days: Int, val label: String, val caption: String) {
    WEEK(7, "7 Days", "Daily average, last 7 days"),
    MONTH(30, "30 Days", "Weekly average, last 30 days"),
    QUARTER(90, "90 Days", "Weekly average, last 90 days");

    val bucketDays: Int get() = if (this == WEEK) 1 else 7

    /** First day included: the range ends today. */
    fun firstDay(today: LocalDate): LocalDate = today.minusDays(days - 1L)
}

/** One chart point: the days starting at [start], and their average (null when there were no readings). */
data class Bucket(val start: LocalDate, val average: Float?)

data class Summary(val average: Int, val highest: Int, val lowest: Int)

object Stats {
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun summary(readings: List<GlucoseReading>): Summary? {
        if (readings.isEmpty()) return null
        val values = readings.map { it.value }
        return Summary(values.average().roundToInt(), values.max(), values.min())
    }

    /** Splits the range into buckets of [HistoryRange.bucketDays], oldest first; the last may be shorter. */
    fun buckets(
        readings: List<GlucoseReading>,
        range: HistoryRange,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Bucket> {
        val first = range.firstDay(today)
        val byBucket = readings.groupBy { r ->
            val day = r.takenAt.toLocalDate(zone)
            (day.toEpochDay() - first.toEpochDay()).toInt() / range.bucketDays
        }
        val count = (range.days + range.bucketDays - 1) / range.bucketDays
        return (0 until count).map { i ->
            Bucket(
                start = first.plusDays(i.toLong() * range.bucketDays),
                average = byBucket[i]?.map { it.value }?.average()?.toFloat(),
            )
        }
    }

    /** Labels under the chart, spread evenly: weekdays, week start dates, or the months the range covers. */
    fun xLabels(range: HistoryRange, today: LocalDate): List<String> {
        val first = range.firstDay(today)
        return when (range) {
            HistoryRange.WEEK -> (0 until range.days).map { first.plusDays(it.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
            HistoryRange.MONTH -> (0 until range.days step range.bucketDays).map { first.plusDays(it.toLong()).format(dayMonth) }
            HistoryRange.QUARTER -> (0 until range.days).map { first.plusDays(it.toLong()).month }.distinct()
                .map { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
        }
    }

    /** Readings grouped by day, newest day first; each day's readings newest first. */
    fun byDay(readings: List<GlucoseReading>, zone: ZoneId = ZoneId.systemDefault()): List<Pair<LocalDate, List<GlucoseReading>>> =
        readings.sortedByDescending { it.takenAt }
            .groupBy { it.takenAt.toLocalDate(zone) }
            .toList()
}

private fun Date.toLocalDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
