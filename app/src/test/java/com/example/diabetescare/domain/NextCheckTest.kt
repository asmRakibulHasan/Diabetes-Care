package com.example.diabetescare.domain

import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class NextCheckTest {
    private fun r(id: String, h: Int, m: Int = 0, on: Boolean = true) =
        Reminder(id, id, h, m, ReadingType.FASTING, on)

    private val reminders = listOf(r("evening", 20, 30), r("morning", 7), r("bedtime", 22, 30, on = false))

    @Test fun picksNextLaterToday() {
        val next = nextCheck(reminders, LocalTime.of(9, 0))!!
        assertEquals("evening", next.reminder.id)
        assertEquals(false, next.isTomorrow)
    }

    @Test fun wrapsToTomorrowAndSkipsDisabled() {
        val next = nextCheck(reminders, LocalTime.of(21, 0))!!
        assertEquals("morning", next.reminder.id)
        assertEquals(true, next.isTomorrow)
    }

    @Test fun noneEnabled() {
        assertNull(nextCheck(listOf(r("a", 8, on = false)), LocalTime.NOON))
    }
}
