package com.example.diabetescare.ui.navigation

import kotlinx.serialization.Serializable

@Serializable object Welcome
@Serializable data class SignIn(val role: String)
@Serializable object PatientRegister
@Serializable object DoctorRegister

// Patient: the tabbed shell plus full-screen pages opened from it.
@Serializable object PatientMain
@Serializable object History
@Serializable object Reminders
@Serializable object Assistant
@Serializable data class ReadingResult(val readingId: String)
@Serializable data class DoctorDetail(val doctorId: String)
@Serializable data class RequestSent(val appointmentId: String)

// Tabs inside PatientMain.
@Serializable object HomeTab
@Serializable object LogTab
@Serializable object DoctorsTab
@Serializable object ProfileTab

// Doctor: the tabbed shell plus full-screen pages opened from it.
@Serializable object DoctorMain
/** [startAt] is the appointment the doctor opened it from (epoch millis), shown in the header. */
@Serializable data class PatientDetails(val patientId: String, val patientName: String, val startAt: Long)

// Tabs inside DoctorMain.
@Serializable object DashboardTab
@Serializable object AppointmentsTab
@Serializable object DoctorAccountTab
