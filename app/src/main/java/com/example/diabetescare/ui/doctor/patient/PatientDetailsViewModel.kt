package com.example.diabetescare.ui.doctor.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.model.DailyActivity
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.Meal
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.AppointmentRepository
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.isPermissionDenied
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.domain.Bucket
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.HistoryRange
import com.example.diabetescare.domain.Stats
import com.example.diabetescare.domain.Summary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

sealed interface PatientDetailsUiState {
    data object Loading : PatientDetailsUiState

    /** The security rules refused the read: the patient keeps their data private (or hasn't booked this doctor). */
    data object Locked : PatientDetailsUiState

    data class Failed(val message: String) : PatientDetailsUiState

    data class Shared(
        val profile: PatientProfile,
        val range: HistoryRange,
        val buckets: List<Bucket>,
        val xLabels: List<String>,
        val rangeSummary: Summary?,
        /** Average of the last 7 days, whatever range the chart shows. */
        val weekAverage: Int?,
        val recent: List<GlucoseReading>,
        val meals: List<Meal>,
        val activity: DailyActivity,
    ) : PatientDetailsUiState
}

/** Short status for the narrow "Latest" card: "In range", "Low", "High", "Very low" or "Very high". */
fun shortStatus(value: Int, targetLow: Int, targetHigh: Int): String = when (GlucoseClassifier.classify(value, targetLow, targetHigh)) {
    GlucoseStatus.IN_RANGE -> "In range"
    GlucoseStatus.LOW -> "Low"
    GlucoseStatus.HIGH -> "High"
    GlucoseStatus.CRITICAL -> if (value < GlucoseClassifier.CRITICAL_LOW) "Very low" else "Very high"
}

/** Whether this doctor has already seen the patient: an approved appointment before [before]. */
fun isReturningPatient(all: List<Appointment>, patientId: String, before: Date): Boolean =
    all.any { it.patientId == patientId && it.status == AppointmentStatus.APPROVED && it.startAt.before(before) }

@OptIn(ExperimentalCoroutinesApi::class)
class PatientDetailsViewModel(
    patients: PatientRepository,
    appointments: AppointmentRepository,
    doctorId: String,
    private val patientId: String,
    private val startAt: Long,
) : ViewModel() {
    private val zone = ZoneId.systemDefault()
    private val range = MutableStateFlow(HistoryRange.WEEK)

    // One date-bounded query per range, as on History. Every range covers at least the last 7 days.
    private val readings = range.flatMapLatest { r ->
        val today = LocalDate.now()
        val since = Date.from(r.firstDay(today).atStartOfDay(zone).toInstant())
        patients.observeReadingsSince(patientId, since).map { Triple(r, today, it) }
    }

    /** Every read is checked by the rules, so if the patient stops sharing while this is open it turns [PatientDetailsUiState.Locked]. */
    val state: StateFlow<PatientDetailsUiState> = combine(
        patients.observeProfile(patientId),
        readings,
        patients.observeRecentReadings(patientId, RECENT_READINGS),
        patients.observeRecentMeals(patientId, RECENT_MEALS),
        patients.observeActivity(patientId, LocalDate.now()),
    ) { profile, (r, today, list), recent, meals, activity ->
        val weekStart = Date.from(HistoryRange.WEEK.firstDay(today).atStartOfDay(zone).toInstant())
        PatientDetailsUiState.Shared(
            profile = profile,
            range = r,
            buckets = Stats.buckets(list, r, today),
            xLabels = Stats.xLabels(r, today),
            rangeSummary = Stats.summary(list),
            weekAverage = Stats.summary(list.filter { !it.takenAt.before(weekStart) })?.average,
            recent = recent,
            meals = meals,
            activity = activity,
        ) as PatientDetailsUiState
    }
        .catch { emit(if (it.isPermissionDenied()) PatientDetailsUiState.Locked else PatientDetailsUiState.Failed(it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PatientDetailsUiState.Loading)

    /** The range the doctor picked; the chart follows a moment later. */
    val selectedRange: StateFlow<HistoryRange> = range

    fun selectRange(r: HistoryRange) { range.value = r }

    /** For the locked page's "New patient" / "Returning patient" line; null until known. Only collected there. */
    val returning: StateFlow<Boolean?> = appointments.observeForDoctor(doctorId)
        .map<List<Appointment>, Boolean?> { isReturningPatient(it, patientId, Date(startAt)) }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private companion object {
        const val RECENT_READINGS = 3L
        const val RECENT_MEALS = 2L
    }
}
