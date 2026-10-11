package com.example.diabetescare.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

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
}
