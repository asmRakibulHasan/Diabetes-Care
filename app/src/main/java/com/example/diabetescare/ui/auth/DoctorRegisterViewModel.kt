package com.example.diabetescare.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.model.Specialization
import com.example.diabetescare.data.model.Weekday
import com.example.diabetescare.data.repo.AuthRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.launch

class DoctorRegisterViewModel(private val auth: AuthRepository) : ViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var password by mutableStateOf("")
    var licenseNo by mutableStateOf("")
    var specialization by mutableStateOf<Specialization?>(null)
    var clinicName by mutableStateOf("")
    var clinicAddress by mutableStateOf("")
    var years by mutableStateOf("")

    /** Mon–Fri open by default, as in the design. */
    val workingDays = mutableStateMapOf<Weekday, Boolean>().apply {
        Weekday.entries.forEach { put(it, it != Weekday.SATURDAY && it != Weekday.SUNDAY) }
    }

    var nameError by mutableStateOf<String?>(null)
    var emailError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)
    var passwordError by mutableStateOf<String?>(null)
    var licenseError by mutableStateOf<String?>(null)
    var specializationError by mutableStateOf<String?>(null)
    var clinicNameError by mutableStateOf<String?>(null)
    var clinicAddressError by mutableStateOf<String?>(null)
    var yearsError by mutableStateOf<String?>(null)
    var daysError by mutableStateOf<String?>(null)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var done by mutableStateOf(false)
        private set

    fun toggleDay(day: Weekday, open: Boolean) { workingDays[day] = open; daysError = null }

    fun selectSpecialization(s: Specialization) { specialization = s; specializationError = null }

    fun submit() {
        nameError = Validators.required(name, "full name")
        emailError = Validators.email(email)
        phoneError = Validators.phone(phone)
        passwordError = Validators.password(password)
        licenseError = Validators.required(licenseNo, "license number")
        specializationError = if (specialization == null) "Choose your specialization." else null
        clinicNameError = Validators.required(clinicName, "clinic name")
        clinicAddressError = Validators.required(clinicAddress, "clinic address")
        yearsError = Validators.years(years)
        daysError = if (workingDays.values.none { it }) "Choose at least one working day." else null
        val errors = listOf(
            nameError, emailError, phoneError, passwordError, licenseError, specializationError,
            clinicNameError, clinicAddressError, yearsError, daysError,
        )
        if (errors.any { it != null }) {
            error = "Please fix the highlighted fields."
            return
        }

        val spec = specialization!!
        val profile = DoctorProfile(
            name = name.trim(),
            phone = phone.trim().ifEmpty { null },
            specialization = spec.label,
            category = spec.category.name,
            licenseNo = licenseNo.trim(),
            clinicName = clinicName.trim(),
            clinicAddress = clinicAddress.trim(),
            yearsExperience = years.trim().toInt(),
            workingDays = workingDays.mapKeys { it.key.name },
        )
        loading = true
        error = null
        viewModelScope.launch {
            try {
                auth.registerDoctor(email.trim(), password, profile)
                done = true
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }
}
