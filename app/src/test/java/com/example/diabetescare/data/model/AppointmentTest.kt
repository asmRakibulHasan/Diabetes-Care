package com.example.diabetescare.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class AppointmentTest {
    private val now = Date(1_000_000)
    private fun appt(at: Long, status: AppointmentStatus) = Appointment("a", "d", "Dr. A", Date(at), status)

    @Test fun upcomingMeansFutureAndStillOn() {
        assertTrue(appt(2_000_000, AppointmentStatus.PENDING).isUpcoming(now))
        assertTrue(appt(2_000_000, AppointmentStatus.APPROVED).isUpcoming(now))
        assertFalse(appt(2_000_000, AppointmentStatus.DECLINED).isUpcoming(now))
        assertFalse(appt(2_000_000, AppointmentStatus.CANCELLED).isUpcoming(now))
        assertFalse(appt(500_000, AppointmentStatus.APPROVED).isUpcoming(now))
    }
}
