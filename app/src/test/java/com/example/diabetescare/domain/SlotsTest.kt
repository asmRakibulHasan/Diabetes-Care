package com.example.diabetescare.domain

import com.example.diabetescare.data.model.DoctorProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class SlotsTest {
    // Mon–Fri, 9 AM – 5 PM, 90-minute slots (the sign-up defaults).
    private val doctor = DoctorProfile(
        workingDays = mapOf("MONDAY" to true, "TUESDAY" to true, "WEDNESDAY" to true, "THURSDAY" to true, "FRIDAY" to true),
    )
    private val monday = LocalDate.of(2026, 10, 12)

    @Test fun slotsFitInsideWorkingHours() {
        assertEquals(
            listOf(LocalTime.of(9, 0), LocalTime.of(10, 30), LocalTime.of(12, 0), LocalTime.of(13, 30), LocalTime.of(15, 0)),
            Slots.times(doctor),
        )
    }

    @Test fun nextAvailableSkipsPastSlotsAndClosedDays() {
        assertEquals(monday, Slots.nextAvailableDay(doctor, monday.atTime(14, 0)))
        // After the last slot starts, the next one is tomorrow.
        assertEquals(monday.plusDays(1), Slots.nextAvailableDay(doctor, monday.atTime(15, 0)))
        // Friday evening skips the weekend.
        assertEquals(monday.plusDays(7), Slots.nextAvailableDay(doctor, monday.plusDays(4).atTime(18, 0)))
        assertNull(Slots.nextAvailableDay(DoctorProfile(), monday.atTime(8, 0)))
    }

    @Test fun upcomingDaysAreNextWorkingDaysWithTimesLeft() {
        val days = Slots.upcomingDays(doctor, monday.atTime(16, 0))
        assertEquals(listOf(13, 14, 15, 16, 19), days.map { it.dayOfMonth })
    }

    @Test fun workingHoursSummary() {
        assertEquals("Mon–Fri, 9 AM – 5 PM", Slots.workingHours(doctor))
        val split = DoctorProfile(workingDays = mapOf("MONDAY" to true, "WEDNESDAY" to true, "SATURDAY" to true, "SUNDAY" to true), startHour = 10, endHour = 13)
        assertEquals("Mon, Wed, Sat, Sun, 10 AM – 1 PM", Slots.workingHours(split))
        assertEquals("No working days set", Slots.workingHours(DoctorProfile()))
    }
}
