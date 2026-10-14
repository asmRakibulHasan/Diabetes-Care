package com.example.diabetescare.ui.doctor.appointments

import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date

class AppointmentDaysTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 10, 15)
    private val now = at(today, 12)

    private fun at(day: LocalDate, hour: Int) = Date.from(day.atTime(hour, 0).toInstant(ZoneOffset.UTC))
    private fun appt(id: String, start: Date, status: AppointmentStatus = AppointmentStatus.APPROVED) =
        Appointment(id = id, doctorId = "d", doctorName = "", startAt = start, status = status)

    private val all = listOf(
        appt("tomorrow", at(today.plusDays(1), 9)),
        appt("later", at(today, 15), AppointmentStatus.CANCELLED),
        appt("soon", at(today, 13), AppointmentStatus.PENDING),
        appt("morning", at(today, 9)),
        appt("yesterday", at(today.minusDays(1), 10), AppointmentStatus.PENDING),
    )

    @Test fun upcomingIsSoonestFirstAndKeepsCancelled() {
        val days = appointmentDays(all, AppointmentsFilter.UPCOMING, now, zone)
        assertEquals(listOf(today, today.plusDays(1)), days.map { it.first })
        assertEquals(listOf("soon", "later"), days[0].second.map { it.id })
    }

    @Test fun pastIsNewestFirst() {
        val days = appointmentDays(all, AppointmentsFilter.PAST, now, zone)
        assertEquals(listOf(today, today.minusDays(1)), days.map { it.first })
        assertEquals(listOf("morning"), days[0].second.map { it.id })
    }

    @Test fun unansweredPastRequestSaysSo() {
        assertEquals("Not answered", statusText(all.last(), now))
        assertEquals("Pending", statusText(all[2], now))
        assertEquals("Confirmed", statusText(all[0], now))
    }
}
