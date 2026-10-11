package com.example.diabetescare.ui.patient.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.domain.Bucket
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

data class HistoryUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val range: HistoryRange = HistoryRange.WEEK,
    val profile: PatientProfile = PatientProfile(),
    val buckets: List<Bucket> = emptyList(),
    val xLabels: List<String> = emptyList(),
    val summary: Summary? = null,
    val days: List<Pair<LocalDate, List<GlucoseReading>>> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(repo: PatientRepository, uid: String) : ViewModel() {
    private val range = MutableStateFlow(HistoryRange.WEEK)

    // One date-bounded query per range: switching ranges swaps the listener.
    private val readings = range.flatMapLatest { r ->
        val today = LocalDate.now()
        val since = Date.from(r.firstDay(today).atStartOfDay(ZoneId.systemDefault()).toInstant())
        repo.observeReadingsSince(uid, since).map { Triple(r, today, it) }
    }

    val state: StateFlow<HistoryUiState> = combine(readings, repo.observeProfile(uid)) { (r, today, list), profile ->
        HistoryUiState(
            loading = false,
            range = r,
            profile = profile,
            buckets = Stats.buckets(list, r, today),
            xLabels = Stats.xLabels(r, today),
            summary = Stats.summary(list),
            days = Stats.byDay(list),
        )
    }
        .catch { emit(HistoryUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    /** The range the user picked; the data in [state] follows a moment later. */
    val selectedRange: StateFlow<HistoryRange> = range

    fun selectRange(r: HistoryRange) { range.value = r }
}
