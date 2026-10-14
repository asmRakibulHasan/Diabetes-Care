package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class DoctorAccessTest {
    private fun appt(doctorId: String, status: AppointmentStatus) =
        Appointment(id = "$doctorId-$status", doctorId = doctorId, doctorName = "", startAt = Date(0), status = status)

    @Test fun onlyPendingOrConfirmedKeepAccess() {
        val appointments = listOf(
            appt("a", AppointmentStatus.CANCELLED),
            appt("b", AppointmentStatus.DECLINED),
            appt("c", AppointmentStatus.PENDING),
            appt("d", AppointmentStatus.APPROVED),
        )
        assertEquals(setOf("a", "b"), staleDoctorIds(listOf("a", "b", "c", "d"), appointments))
    }

    @Test fun anotherActiveAppointmentKeepsAccess() {
        val appointments = listOf(appt("a", AppointmentStatus.CANCELLED), appt("a", AppointmentStatus.APPROVED))
        assertEquals(emptySet<String>(), staleDoctorIds(listOf("a"), appointments))
    }

    @Test fun doctorWithNoAppointmentsIsStale() {
        assertEquals(setOf("x"), staleDoctorIds(listOf("x"), emptyList()))
    }
}
