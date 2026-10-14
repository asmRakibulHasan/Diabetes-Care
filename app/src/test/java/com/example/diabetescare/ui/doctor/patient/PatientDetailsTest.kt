package com.example.diabetescare.ui.doctor.patient

import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class PatientDetailsTest {
    @Test fun shortStatusFitsTheLatestCard() {
        assertEquals("In range", shortStatus(120, 70, 180))
        assertEquals("Low", shortStatus(62, 70, 180))
        assertEquals("High", shortStatus(212, 70, 180))
        assertEquals("Very low", shortStatus(50, 70, 180))
        assertEquals("Very high", shortStatus(312, 70, 180))
    }

    private fun appt(patient: String, at: Long, status: AppointmentStatus) =
        Appointment(id = "$patient$at", doctorId = "d", doctorName = "", startAt = Date(at), status = status, patientId = patient)

    @Test fun returningOnlyAfterAnEarlierApprovedVisit() {
        val now = Date(1_000)
        assertFalse(isReturningPatient(listOf(appt("p", 1_000, AppointmentStatus.APPROVED)), "p", now))
        assertFalse(isReturningPatient(listOf(appt("p", 500, AppointmentStatus.DECLINED)), "p", now))
        assertFalse(isReturningPatient(listOf(appt("other", 500, AppointmentStatus.APPROVED)), "p", now))
        assertTrue(isReturningPatient(listOf(appt("p", 500, AppointmentStatus.APPROVED)), "p", now))
    }
}
