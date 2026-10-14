package com.example.diabetescare.ui.doctor.appointments

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.repo.AppointmentRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

enum class AppointmentsFilter(val label: String) { UPCOMING("Upcoming"), PAST("Past") }

data class AppointmentsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val filter: AppointmentsFilter = AppointmentsFilter.UPCOMING,
    /** Days with their appointments, in the order shown. */
    val days: List<Pair<LocalDate, List<Appointment>>> = emptyList(),
)

/**
 * The doctor's appointments for [filter], grouped by day. Upcoming (not started yet) runs soonest
 * first and keeps declined and cancelled ones, so cancellations are visible; past runs newest first.
 */
fun appointmentDays(all: List<Appointment>, filter: AppointmentsFilter, now: Date, zone: ZoneId): List<Pair<LocalDate, List<Appointment>>> {
    val chosen = when (filter) {
        AppointmentsFilter.UPCOMING -> all.filter { it.startAt.after(now) }.sortedBy { it.startAt }
        AppointmentsFilter.PAST -> all.filter { !it.startAt.after(now) }.sortedByDescending { it.startAt }
    }
    return chosen.groupBy { Instant.ofEpochMilli(it.startAt.time).atZone(zone).toLocalDate() }.toList()
}

/** Status text for a row: a request whose time passed without an answer is "Not answered". */
fun statusText(a: Appointment, now: Date): String =
    if (a.status == AppointmentStatus.PENDING && !a.startAt.after(now)) "Not answered" else a.status.label

class AppointmentsViewModel(private val appointments: AppointmentRepository, uid: String) : ViewModel() {
    private val zone = ZoneId.systemDefault()
    private val filter = MutableStateFlow(AppointmentsFilter.UPCOMING)

    val state: StateFlow<AppointmentsUiState> = combine(appointments.observeForDoctor(uid), filter) { all, f ->
        AppointmentsUiState(loading = false, filter = f, days = appointmentDays(all, f, Date(), zone))
    }
        .catch { emit(AppointmentsUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppointmentsUiState())

    fun selectFilter(f: AppointmentsFilter) { filter.value = f }

    /** Requests being approved or declined right now. The list itself updates live when it's done. */
    val busy = mutableStateMapOf<String, Boolean>()
    val actionErrors = mutableStateMapOf<String, String>()

    fun approve(a: Appointment) = act(a) { appointments.approve(a) }
    fun decline(a: Appointment) = act(a) { appointments.decline(a) }

    private fun act(a: Appointment, write: suspend () -> Unit) {
        busy[a.id] = true
        actionErrors.remove(a.id)
        viewModelScope.launch {
            try {
                write()
            } catch (e: Exception) {
                actionErrors[a.id] = e.toUserMessage()
            } finally {
                busy.remove(a.id)
            }
        }
    }
}
