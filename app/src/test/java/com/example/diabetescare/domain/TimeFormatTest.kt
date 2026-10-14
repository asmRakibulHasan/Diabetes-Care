package com.example.diabetescare.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Date

class TimeFormatTest {
    private val today = LocalDate.of(2026, 10, 4) // a Sunday

    @Test fun dayLabelNamesTodayAndYesterday() {
        assertEquals("Today, 4 Oct", TimeFormat.dayLabel(today, today))
        assertEquals("Yesterday, 3 Oct", TimeFormat.dayLabel(today.minusDays(1), today))
        assertEquals("Fri, 2 Oct", TimeFormat.dayLabel(today.minusDays(2), today))
    }

    @Test fun upcomingDayNamesTodayAndTomorrow() {
        assertEquals("Today", TimeFormat.upcomingDay(today, today))
        assertEquals("Tomorrow", TimeFormat.upcomingDay(today.plusDays(1), today))
        assertEquals("Tue, 6 Oct", TimeFormat.upcomingDay(today.plusDays(2), today))
    }

    @Test fun dayHeadingIsShortForRecentDays() {
        assertEquals("Today", TimeFormat.dayHeading(today, today))
        assertEquals("Yesterday", TimeFormat.dayHeading(today.minusDays(1), today))
        assertEquals("Fri, 2 Oct", TimeFormat.dayHeading(today.minusDays(2), today))
    }

    @Test fun compactShowsTimeForRecentDaysOnly() {
        fun at(day: LocalDate, h: Int, m: Int) = Date.from(day.atTime(h, m).toInstant(ZoneOffset.UTC))
        assertEquals("7:00 AM", TimeFormat.compact(at(today, 7, 0), ZoneOffset.UTC, today))
        assertEquals("Yest. 2:30 PM", TimeFormat.compact(at(today.minusDays(1), 14, 30), ZoneOffset.UTC, today))
        assertEquals("2 Oct", TimeFormat.compact(at(today.minusDays(2), 9, 0), ZoneOffset.UTC, today))
    }

    @Test fun greetingSaysHelloAfterMidnight() {
        assertEquals("Hello", TimeFormat.greeting(LocalTime.of(2, 30)))
        assertEquals("Good morning", TimeFormat.greeting(LocalTime.of(5, 0)))
        assertEquals("Good afternoon", TimeFormat.greeting(LocalTime.of(16, 59)))
        assertEquals("Good evening", TimeFormat.greeting(LocalTime.of(23, 59)))
    }
}
