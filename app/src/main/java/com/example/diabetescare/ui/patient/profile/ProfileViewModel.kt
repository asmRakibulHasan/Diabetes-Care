package com.example.diabetescare.ui.patient.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.Gender
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.DoctorRepository
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.enumOr
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.ui.auth.Validators
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

data class ProfileUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val name: String = "",
    val profile: PatientProfile = PatientProfile(),
    /** The doctors in `doctorIds`: the ones who can see the data while sharing is on. */
    val doctorNames: List<String> = emptyList(),
)

/** "Sarah Ahmed" → "Dr. Sarah Ahmed"; names typed with the title keep it. */
fun withDoctorTitle(name: String): String = if (name.startsWith("Dr.") || name.startsWith("Dr ")) name else "Dr. $name"

/** The line under the sharing choice: who can see the data now. */
fun sharedWithText(doctorNames: List<String>): String {
    if (doctorNames.isEmpty()) return "No doctors yet. Doctors you book with will be able to view it."
    val names = doctorNames.map(::withDoctorTitle)
    val list = if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " and " + names.last()
    return "Shared with $list. You can stop sharing at any time."
}

/** "8 glasses · 7,000 steps · 30 min", as on the design's Daily targets row. */
fun goalsText(p: PatientProfile): String {
    val steps = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(p.goalSteps)
    return "${p.goalWater} ${if (p.goalWater == 1) "glass" else "glasses"} · $steps steps · ${p.goalActiveMin} min"
}

/** "6.7%", or null when not set. */
fun hba1cText(hba1c: Double?): String? = hba1c?.let { String.format(Locale.ENGLISH, "%.1f%%", it) }

/** The edit sheet's fields, prefilled from the saved profile. */
class ProfileForm(name: String, p: PatientProfile) {
    var name by mutableStateOf(name)
    var age by mutableStateOf(if (p.age > 0) p.age.toString() else "")
    var gender by mutableStateOf(p.gender?.let { runCatching { Gender.valueOf(it) }.getOrNull() })
    var diabetesType by mutableStateOf(enumOr(p.diabetesType, DiabetesType.TYPE_2))
    var medication by mutableStateOf(p.medication.orEmpty())
    var hba1c by mutableStateOf(p.hba1c?.toString().orEmpty())

    var nameError by mutableStateOf<String?>(null)
    var ageError by mutableStateOf<String?>(null)
    var hba1cError by mutableStateOf<String?>(null)

    /** Tapping the selected gender again clears it (the field is optional). */
    fun toggleGender(g: Gender) { gender = if (gender == g) null else g }

    /** Checks every field; true when the form can be saved. */
    fun validate(): Boolean {
        nameError = Validators.required(name, "full name")
        ageError = Validators.age(age)
        hba1cError = Validators.hba1c(hba1c)
        return nameError == null && ageError == null && hba1cError == null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val patients: PatientRepository,
    private val doctors: DoctorRepository,
    private val uid: String,
) : ViewModel() {

    // Follow each booked doctor's name; a doctor whose profile can't be read is left out.
    private val profileAndDoctors = patients.observeProfile(uid).flatMapLatest { profile ->
        val names = if (profile.doctorIds.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(profile.doctorIds.map { id -> doctors.observeDoctor(id).catch { emit(null) } }) { all ->
                all.mapNotNull { it?.name }
            }
        }
        names.map { profile to it }
    }

    val state: StateFlow<ProfileUiState> = combine(patients.observeName(uid), profileAndDoctors) { name, (profile, doctorNames) ->
        ProfileUiState(loading = false, name = name, profile = profile, doctorNames = doctorNames)
    }
        .catch { emit(ProfileUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    var sharingError by mutableStateOf<String?>(null)
        private set

    /** Firestore shows the change at once from its cache, so the radio needs no state of its own. */
    fun setSharing(share: Boolean) {
        if (share == state.value.profile.shareWithDoctors) return
        sharingError = null
        viewModelScope.launch {
            try {
                patients.setSharing(uid, share)
            } catch (e: Exception) {
                sharingError = e.toUserMessage()
            }
        }
    }

    /** The open edit sheet's fields; null when the sheet is closed. */
    var form by mutableStateOf<ProfileForm?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<String?>(null)
        private set

    fun startEdit() {
        val s = state.value
        saveError = null
        form = ProfileForm(s.name, s.profile)
    }

    fun cancelEdit() {
        if (!saving) form = null
    }

    fun save() {
        val f = form ?: return
        if (!f.validate()) {
            saveError = "Please fix the highlighted fields."
            return
        }
        saving = true
        saveError = null
        viewModelScope.launch {
            try {
                patients.updateProfile(
                    uid,
                    name = f.name.trim(),
                    age = f.age.trim().toInt(),
                    gender = f.gender,
                    diabetesType = f.diabetesType,
                    medication = f.medication.trim().ifEmpty { null },
                    hba1c = f.hba1c.trim().replace(',', '.').toDoubleOrNull(),
                )
                form = null
            } catch (e: Exception) {
                saveError = e.toUserMessage()
            } finally {
                saving = false
            }
        }
    }
}
