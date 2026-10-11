package com.example.diabetescare.domain

import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.ReadingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date

class StatsTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 10, 4) // Sunday

    private fun reading(day: LocalDate, hour: Int, value: Int) =
        GlucoseReading("$day-$hour", value, ReadingType.FASTING, Date.from(day.atTime(hour, 0).toInstant(zone)))

    @Test fun summaryAveragesAllReadings() {
        val s = Stats.summary(listOf(reading(today, 7, 100), reading(today, 9, 151), reading(today, 20, 212)))!!
        assertEquals(154, s.average)
        assertEquals(212, s.highest)
        assertEquals(100, s.lowest)
        assertNull(Stats.summary(emptyList()))
    }

    @Test fun weekHasOneBucketPerDayWithGaps() {
        val readings = listOf(reading(today, 7, 100), reading(today, 20, 140), reading(today.minusDays(6), 8, 90))
        val b = Stats.buckets(readings, HistoryRange.WEEK, today, zone)
        assertEquals(7, b.size)
        assertEquals(today.minusDays(6), b.first().start)
        assertEquals(90f, b.first().average)
        assertNull(b[3].average)
        assertEquals(120f, b.last().average)
        assertEquals(listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), Stats.xLabels(HistoryRange.WEEK, today))
    }

    @Test fun monthUsesWeeklyBucketsEndingToday() {
        val b = Stats.buckets(listOf(reading(today, 7, 130)), HistoryRange.MONTH, today, zone)
        assertEquals(5, b.size) // 4 full weeks + 2 days
        assertEquals(LocalDate.of(2026, 9, 5), b.first().start)
        assertEquals(130f, b.last().average)
        assertEquals("5 Sep", Stats.xLabels(HistoryRange.MONTH, today).first())
        assertEquals(listOf("Jul", "Aug", "Sep", "Oct"), Stats.xLabels(HistoryRange.QUARTER, today))
    }

    @Test fun byDayIsNewestFirst() {
        val days = Stats.byDay(listOf(reading(today.minusDays(1), 22, 132), reading(today, 7, 104), reading(today, 14, 178)), zone)
        assertEquals(listOf(today, today.minusDays(1)), days.map { it.first })
        assertEquals(listOf(178, 104), days.first().second.map { it.value })
    }
}
