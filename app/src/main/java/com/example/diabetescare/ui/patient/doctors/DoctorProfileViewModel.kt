package com.example.diabetescare.ui.patient.doctors

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.repo.AppointmentRepository
import com.example.diabetescare.data.repo.DoctorRepository
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.RequestQueuedException
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.domain.Slots
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date

data class DoctorProfileUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val doctor: DoctorProfile? = null,
    /** The next working days with times left, before bookings are taken out. */
    val days: List<LocalDate> = emptyList(),
    /** Start times (epoch millis) other patients have already taken. */
    val booked: Set<Long> = emptySet(),
)

class DoctorProfileViewModel(
    doctorRepo: DoctorRepository,
    private val patientRepo: PatientRepository,
    private val appointments: AppointmentRepository,
    private val uid: String,
    doctorId: String,
) : ViewModel() {
    private val zone = ZoneId.systemDefault()

    val state: StateFlow<DoctorProfileUiState> = combine(
        doctorRepo.observeDoctor(doctorId),
        // If taken times can't be read, still show the profile: the rules refuse a double booking anyway.
        doctorRepo.observeBookedSlots(doctorId, Date()).catch { emit(emptySet()) },
    ) { doctor, booked ->
        DoctorProfileUiState(
            loading = false,
            error = if (doctor == null) "This doctor’s profile is no longer available." else null,
            doctor = doctor,
            days = doctor?.let { Slots.upcomingDays(it, LocalDateTime.now()) }.orEmpty(),
            booked = booked,
        )
    }
        .catch { emit(DoctorProfileUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DoctorProfileUiState())

    /** Null until the user taps a day; the screen then shows the first day. */
    var date by mutableStateOf<LocalDate?>(null)
        private set
    var time by mutableStateOf<LocalTime?>(null)
        private set

    var sending by mutableStateOf(false)
        private set
    var requestError by mutableStateOf<String?>(null)
        private set
    /** Id of the appointment just requested; the screen moves on when it's set. */
    var requestedId by mutableStateOf<String?>(null)
        private set

    fun selectDate(d: LocalDate) { date = d; time = null; requestError = null }
    fun selectTime(t: LocalTime) { time = t; requestError = null }

    /** Times still free on [day]: not started yet and not booked by someone else. */
    fun freeTimes(s: DoctorProfileUiState, day: LocalDate): List<LocalTime> {
        val doctor = s.doctor ?: return emptyList()
        return Slots.openTimes(doctor, day, LocalDateTime.now())
            .filter { day.atTime(it).atZone(zone).toInstant().toEpochMilli() !in s.booked }
    }

    fun request(day: LocalDate, at: LocalTime) {
        val doctor = state.value.doctor ?: return
        sending = true
        requestError = null
        viewModelScope.launch {
            try {
                val name = patientRepo.observeName(uid).first()
                val start = Date.from(day.atTime(at).atZone(zone).toInstant())
                requestedId = appointments.request(uid, name, doctor, start)
            } catch (e: RequestQueuedException) {
                // Offline: Firestore sends it later. Show it (marked as waiting) rather than an error.
                requestedId = e.appointmentId
            } catch (e: Exception) {
                requestError = e.toUserMessage()
                time = null
            } finally {
                sending = false
            }
        }
    }
}
