package com.example.diabetescare.reminders

import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class ReminderSchedulerTest {
    private val zone = ZoneOffset.UTC
    private val now = LocalDateTime.of(2026, 10, 12, 9, 0)

    private fun millis(t: LocalDateTime) = t.toInstant(zone).toEpochMilli()

    @Test fun nextAtIsLaterTodayOrTomorrow() {
        assertEquals(millis(now.withHour(20).withMinute(30)), ReminderScheduler.nextAt(20, 30, now, zone))
        assertEquals(millis(now.plusDays(1).withHour(7)), ReminderScheduler.nextAt(7, 0, now, zone))
        // A reminder for exactly now goes to tomorrow, so it can't fire twice.
        assertEquals(millis(now.plusDays(1)), ReminderScheduler.nextAt(9, 0, now, zone))
    }

    @Test fun storedFormatRoundTrips() {
        val r = Reminder("abc", "Evening check", 20, 30, ReadingType.AFTER_MEAL, enabled = true)
        assertEquals(r, ReminderScheduler.decode(ReminderScheduler.encode(r)))
        assertEquals(null, ReminderScheduler.decode("broken"))
    }
}
