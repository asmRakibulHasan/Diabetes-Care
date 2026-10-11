package com.example.diabetescare.ui.doctor.dashboard

import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.model.AppointmentStatus.APPROVED
import com.example.diabetescare.data.model.AppointmentStatus.CANCELLED
import com.example.diabetescare.data.model.AppointmentStatus.DECLINED
import com.example.diabetescare.data.model.AppointmentStatus.PENDING
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date

class DashboardStateTest {
    private val zone = ZoneOffset.UTC
    private val now = LocalDateTime.of(2026, 10, 12, 11, 0)
    private fun at(t: LocalDateTime) = Date.from(t.toInstant(zone))
    private fun appt(id: String, t: LocalDateTime, s: AppointmentStatus) = Appointment(id, "doc", "Dr. A", at(t), s, patientId = "p$id")

    private val all = listOf(
        appt("pastPending", now.minusHours(2), PENDING),
        appt("morning", now.minusHours(1), APPROVED),
        appt("noon", now.plusHours(1), APPROVED),
        appt("evening", now.plusHours(5), APPROVED),
        appt("tomorrowOk", now.plusDays(1), APPROVED),
        appt("tomorrowAsk", now.plusDays(1), PENDING),
        appt("cancelled", now.plusHours(2), CANCELLED),
        appt("declinedHere", now.plusDays(2), DECLINED),
    )

    @Test fun requestsAreFuturePendingPlusAnsweredHere() {
        val s = dashboardState(all, setOf("declinedHere"), at(now), zone, "Dr. A")
        assertEquals(listOf("tomorrowAsk", "declinedHere"), s.requests.map { it.id })
        assertEquals(1, s.pendingCount)
    }

    @Test fun scheduleIsTodaysApprovedWithNextMarked() {
        val s = dashboardState(all, emptySet(), at(now), zone, "Dr. A")
        assertEquals(listOf("morning", "noon", "evening"), s.schedule.map { it.id })
        assertEquals("noon", s.nextId)
    }

    @Test fun greetingUsesTitleAndSurname() {
        assertEquals("Dr. Ahmed", doctorGreetingName("Dr. Sarah Ahmed"))
        assertEquals("Dr. Ahmed", doctorGreetingName("Sarah Ahmed"))
        assertEquals("", doctorGreetingName(""))
    }
}
