package com.example.diabetescare.ui.doctor.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.model.Specialization
import com.example.diabetescare.data.model.Weekday
import com.example.diabetescare.data.repo.DoctorRepository
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.domain.Slots
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.Validators
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

data class DoctorAccountUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val doctor: DoctorProfile? = null,
)

/** One row of the working-hours card: "Monday – Friday" with "9:00 AM – 5:00 PM", or null hours for Closed. */
data class HoursRow(val days: String, val hours: String?)

fun hourText(h: Int): String = TimeFormat.time(LocalTime.of(h % 24, 0))

/** Neighbouring days with the same open/closed state share a row, as in the design. */
fun hoursRows(d: DoctorProfile): List<HoursRow> {
    val hours = "${hourText(d.startHour)} – ${hourText(d.endHour)}"
    val runs = mutableListOf<MutableList<Weekday>>()
    Weekday.entries.forEach { day ->
        val open = d.workingDays[day.name] == true
        val last = runs.lastOrNull()
        if (last != null && (d.workingDays[last.first().name] == true) == open) last.add(day) else runs.add(mutableListOf(day))
    }
    return runs.map { run ->
        val label = if (run.size == 1) run.single().label else "${run.first().label} – ${run.last().label}"
        HoursRow(label, if (d.workingDays[run.first().name] == true) hours else null)
    }
}

/** The details sheet's fields, prefilled from the saved profile. */
class DetailsForm(d: DoctorProfile) {
    var name by mutableStateOf(d.name)
    var phone by mutableStateOf(d.phone.orEmpty())
    var specialization by mutableStateOf(Specialization.entries.firstOrNull { it.label == d.specialization })
    var licenseNo by mutableStateOf(d.licenseNo)
    var clinicName by mutableStateOf(d.clinicName)
    var clinicAddress by mutableStateOf(d.clinicAddress)
    var years by mutableStateOf(d.yearsExperience.toString())

    var nameError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)
    var specializationError by mutableStateOf<String?>(null)
    var licenseError by mutableStateOf<String?>(null)
    var clinicNameError by mutableStateOf<String?>(null)
    var clinicAddressError by mutableStateOf<String?>(null)
    var yearsError by mutableStateOf<String?>(null)

    /** Same checks as doctor sign-up; true when the form can be saved. */
    fun validate(): Boolean {
        nameError = Validators.required(name, "full name")
        phoneError = Validators.phone(phone)
        specializationError = if (specialization == null) "Choose your specialization." else null
        licenseError = Validators.required(licenseNo, "license number")
        clinicNameError = Validators.required(clinicName, "clinic name")
        clinicAddressError = Validators.required(clinicAddress, "clinic address")
        yearsError = Validators.years(years)
        return listOf(nameError, phoneError, specializationError, licenseError, clinicNameError, clinicAddressError, yearsError)
            .all { it == null }
    }
}

/** The hours sheet's fields. The hours must leave room for at least one appointment of the doctor's slot length. */
class HoursForm(private val doctor: DoctorProfile) {
    val days = mutableStateMapOf<Weekday, Boolean>().apply { Weekday.entries.forEach { put(it, doctor.workingDays[it.name] == true) } }
    var startHour by mutableStateOf(doctor.startHour)
    var endHour by mutableStateOf(doctor.endHour)
    var error by mutableStateOf<String?>(null)

    fun validate(): Boolean {
        error = when {
            days.values.none { it } -> "Choose at least one working day."
            Slots.times(doctor.copy(startHour = startHour, endHour = endHour)).isEmpty() ->
                "Closing must be at least ${doctor.slotMinutes} minutes after opening, so one appointment fits."
            else -> null
        }
        return error == null
    }
}

class DoctorAccountViewModel(private val doctors: DoctorRepository, private val uid: String) : ViewModel() {

    val state: StateFlow<DoctorAccountUiState> = doctors.observeDoctor(uid)
        .map { DoctorAccountUiState(loading = false, doctor = it, error = if (it == null) "Your doctor profile couldn’t be found." else null) }
        .catch { emit(DoctorAccountUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DoctorAccountUiState())

    /** The open sheet's fields; null when that sheet is closed. */
    var details by mutableStateOf<DetailsForm?>(null)
        private set
    var hours by mutableStateOf<HoursForm?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<String?>(null)
        private set

    fun editDetails() {
        val d = state.value.doctor ?: return
        saveError = null
        details = DetailsForm(d)
    }

    fun editHours() {
        val d = state.value.doctor ?: return
        saveError = null
        hours = HoursForm(d)
    }

    fun closeSheet() {
        if (saving) return
        details = null
        hours = null
    }

    fun saveDetails() {
        val f = details ?: return
        if (!f.validate()) {
            saveError = "Please fix the highlighted fields."
            return
        }
        save {
            doctors.updateDetails(
                uid,
                name = f.name.trim(),
                phone = f.phone.trim().ifEmpty { null },
                specialization = f.specialization!!,
                licenseNo = f.licenseNo.trim(),
                clinicName = f.clinicName.trim(),
                clinicAddress = f.clinicAddress.trim(),
                yearsExperience = f.years.trim().toInt(),
            )
        }
    }

    fun saveHours() {
        val f = hours ?: return
        if (!f.validate()) return
        save { doctors.setHours(uid, f.days.toMap(), f.startHour, f.endHour) }
    }

    private fun save(write: suspend () -> Unit) {
        saving = true
        saveError = null
        viewModelScope.launch {
            try {
                write()
                details = null
                hours = null
            } catch (e: Exception) {
                saveError = e.toUserMessage()
            } finally {
                saving = false
            }
        }
    }
}
