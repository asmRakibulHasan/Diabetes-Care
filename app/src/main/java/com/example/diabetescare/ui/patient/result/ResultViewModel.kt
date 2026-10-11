package com.example.diabetescare.ui.patient.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.NextCheck
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.domain.nextCheck
import com.example.diabetescare.reminders.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

data class ResultUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val reading: GlucoseReading? = null,
    val profile: PatientProfile = PatientProfile(),
    val nextCheck: NextCheck? = null,
) {
    val status: GlucoseStatus? get() = reading?.let { GlucoseClassifier.classify(it.value, profile.targetLow, profile.targetHigh) }
}

class ResultViewModel(
    repo: PatientRepository,
    private val scheduler: ReminderScheduler,
    uid: String,
    private val readingId: String,
) : ViewModel() {

    val state: StateFlow<ResultUiState> = combine(
        repo.observeReading(uid, readingId),
        repo.observeProfile(uid),
        repo.observeReminders(uid),
    ) { reading, profile, reminders ->
        ResultUiState(
            loading = false,
            error = if (reading == null) "This reading couldn’t be found." else null,
            reading = reading,
            profile = profile,
            nextCheck = nextCheck(reminders, LocalTime.now()),
        )
    }
        .catch { emit(ResultUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResultUiState())

    /** Schedules a one-off "check again" notification and returns when it will fire, e.g. "3:10 PM". */
    fun remindIn(minutes: Long): String {
        val value = state.value.reading?.value
        val at = Instant.now().plusSeconds(minutes * 60)
        val wait = if (minutes >= 60) "${minutes / 60} hours" else "$minutes minutes"
        scheduler.scheduleOnce(
            atMillis = at.toEpochMilli(),
            requestCode = readingId.hashCode(),
            title = "Time to check your glucose",
            text = if (value != null) "It’s been $wait since your reading of $value mg/dL." else "Check your blood glucose again.",
        )
        return TimeFormat.time(at.atZone(ZoneId.systemDefault()).toLocalTime())
    }
}
