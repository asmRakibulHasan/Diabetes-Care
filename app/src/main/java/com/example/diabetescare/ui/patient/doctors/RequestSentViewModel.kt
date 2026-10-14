package com.example.diabetescare.ui.patient.doctors

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.repo.AppointmentRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RequestSentUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val appointment: Appointment? = null,
)

class RequestSentViewModel(private val repo: AppointmentRepository, appointmentId: String) : ViewModel() {

    val state: StateFlow<RequestSentUiState> = repo.observe(appointmentId)
        .map { RequestSentUiState(loading = false, error = if (it == null) NOT_FOUND else null, appointment = it) }
        .catch { emit(RequestSentUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RequestSentUiState())

    var cancelling by mutableStateOf(false)
        private set
    var cancelError by mutableStateOf<String?>(null)
        private set

    fun cancel() {
        val appointment = state.value.appointment ?: return
        cancelling = true
        cancelError = null
        viewModelScope.launch {
            try {
                repo.cancel(appointment)
            } catch (e: Exception) {
                cancelError = e.toUserMessage()
            } finally {
                cancelling = false
            }
        }
    }
}

/** Also what a request sent offline turns into if the server refuses it later (the time was taken). */
private const val NOT_FOUND =
    "This appointment isn’t available any more. If you booked it while offline, someone else may have taken the time; please book again."
