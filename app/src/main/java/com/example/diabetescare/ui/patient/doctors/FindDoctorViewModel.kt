package com.example.diabetescare.ui.patient.doctors

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DoctorCategory
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.repo.DoctorRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FindDoctorUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val category: DoctorCategory? = null,
    /** How many doctors exist before filtering, to tell "none yet" from "no matches". */
    val total: Int = 0,
    val doctors: List<DoctorProfile> = emptyList(),
)

/** Doctors matching [query] (name, specialization or clinic) and [category] (null = all). */
fun filterDoctors(doctors: List<DoctorProfile>, query: String, category: DoctorCategory?): List<DoctorProfile> {
    val q = query.trim()
    return doctors.filter { d ->
        (category == null || d.category == category.name) &&
            (q.isEmpty() || listOf(d.name, d.specialization, d.clinicName).any { it.contains(q, ignoreCase = true) })
    }
}

class FindDoctorViewModel(repo: DoctorRepository) : ViewModel() {
    /** The search box reads this directly, so typing never waits on the list. */
    var query by mutableStateOf("")
        private set
    private val category = MutableStateFlow<DoctorCategory?>(null)

    val state: StateFlow<FindDoctorUiState> = combine(repo.observeDoctors(), snapshotFlow { query }, category) { all, q, c ->
        FindDoctorUiState(loading = false, category = c, total = all.size, doctors = filterDoctors(all, q, c))
    }
        .catch { emit(FindDoctorUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FindDoctorUiState())

    fun onQueryChange(q: String) { query = q }
    fun selectCategory(c: DoctorCategory?) { category.value = c }
}
