package com.example.diabetescare.ui.patient.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.model.DailyActivity
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.domain.NextCheck
import com.example.diabetescare.domain.nextCheck
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalTime
import java.util.Date

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val firstName: String = "",
    val profile: PatientProfile = PatientProfile(),
    val latest: GlucoseReading? = null,
    val activity: DailyActivity = DailyActivity(),
    val nextCheck: NextCheck? = null,
    val appointment: Appointment? = null,
)

class HomeViewModel(repo: PatientRepository, uid: String) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        repo.observeName(uid),
        repo.observeProfile(uid),
        repo.observeLatestReading(uid),
        repo.observeActivity(uid, LocalDate.now()),
        combine(repo.observeReminders(uid), repo.observeAppointments(uid)) { r, a -> r to a },
    ) { name, profile, latest, activity, (reminders, appointments) ->
        val now = Date()
        HomeUiState(
            loading = false,
            firstName = name.substringBefore(' '),
            profile = profile,
            latest = latest,
            activity = activity,
            nextCheck = nextCheck(reminders, LocalTime.now()),
            appointment = appointments.firstOrNull {
                it.startAt.after(now) && (it.status == AppointmentStatus.PENDING || it.status == AppointmentStatus.APPROVED)
            },
        )
    }
        .catch { emit(HomeUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
