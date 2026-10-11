package com.example.diabetescare.ui.doctor.dashboard

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.repo.AppointmentRepository
import com.example.diabetescare.data.repo.DoctorRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.util.Date

data class DashboardUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val doctorName: String = "",
    /** Pending requests still ahead, plus ones answered on this visit (shown with their result). */
    val requests: List<Appointment> = emptyList(),
    val pendingCount: Int = 0,
    /** Today's approved appointments. */
    val schedule: List<Appointment> = emptyList(),
    /** The schedule entry still to come soonest, marked "Next". */
    val nextId: String? = null,
)

/** The dashboard's lists from all of a doctor's appointments. Pure, so it can be unit tested. */
fun dashboardState(all: List<Appointment>, answeredHere: Set<String>, now: Date, zone: ZoneId, doctorName: String): DashboardUiState {
    fun day(d: Date) = Instant.ofEpochMilli(d.time).atZone(zone).toLocalDate()
    val today = day(now)
    val requests = all.filter { it.id in answeredHere || (it.status == AppointmentStatus.PENDING && it.startAt.after(now)) }
    val schedule = all.filter { it.status == AppointmentStatus.APPROVED && day(it.startAt) == today }
    return DashboardUiState(
        loading = false,
        doctorName = doctorName,
        requests = requests,
        pendingCount = requests.count { it.id !in answeredHere },
        schedule = schedule,
        nextId = schedule.firstOrNull { it.startAt.after(now) }?.id,
    )
}

class DashboardViewModel(
    private val doctors: DoctorRepository,
    private val appointments: AppointmentRepository,
    uid: String,
) : ViewModel() {
    /** Requests answered on this visit: they stay in place showing the result, as in the design. */
    val answered = mutableStateMapOf<String, AppointmentStatus>()
    /** Requests being approved or declined right now. */
    val busy = mutableStateMapOf<String, Boolean>()
    val actionErrors = mutableStateMapOf<String, String>()
    /** Patient id → whether their health data is shared with this doctor (missing = still checking). */
    val sharing = mutableStateMapOf<String, Boolean>()
    private val sharingChecked = mutableSetOf<String>()

    val state: StateFlow<DashboardUiState> = combine(
        doctors.observeDoctor(uid),
        appointments.observeForDoctor(uid),
        snapshotFlow { answered.keys.toSet() },
    ) { doctor, all, answeredHere ->
        dashboardState(all, answeredHere, Date(), ZoneId.systemDefault(), doctor?.name.orEmpty())
            .also { s -> s.schedule.forEach { checkSharing(it.patientId) } }
    }
        .catch { emit(DashboardUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun approve(a: Appointment) = act(a, AppointmentStatus.APPROVED) { appointments.approve(a) }
    fun decline(a: Appointment) = act(a, AppointmentStatus.DECLINED) { appointments.decline(a) }

    private fun act(a: Appointment, result: AppointmentStatus, write: suspend () -> Unit) {
        busy[a.id] = true
        actionErrors.remove(a.id)
        viewModelScope.launch {
            try {
                write()
                answered[a.id] = result
            } catch (e: Exception) {
                actionErrors[a.id] = e.toUserMessage()
            } finally {
                busy.remove(a.id)
            }
        }
    }

    /** Asks once per patient whether the rules let this doctor read their data. */
    private fun checkSharing(patientId: String) {
        if (patientId.isEmpty() || !sharingChecked.add(patientId)) return
        viewModelScope.launch {
            sharing[patientId] = runCatching { doctors.canSeePatient(patientId) }.getOrDefault(false)
        }
    }
}
