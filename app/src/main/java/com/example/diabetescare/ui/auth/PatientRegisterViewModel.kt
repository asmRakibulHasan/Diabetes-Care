package com.example.diabetescare.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.Gender
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.AuthRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.launch

class PatientRegisterViewModel(private val auth: AuthRepository) : ViewModel() {
    var name by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var age by mutableStateOf("")
    var gender by mutableStateOf<Gender?>(null)
    var diabetesType by mutableStateOf<DiabetesType?>(null)
    var hba1c by mutableStateOf("")

    var nameError by mutableStateOf<String?>(null)
    var emailError by mutableStateOf<String?>(null)
    var passwordError by mutableStateOf<String?>(null)
    var ageError by mutableStateOf<String?>(null)
    var typeError by mutableStateOf<String?>(null)
    var hba1cError by mutableStateOf<String?>(null)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var done by mutableStateOf(false)
        private set

    /** Tapping the selected gender again clears it (the field is optional). */
    fun toggleGender(g: Gender) { gender = if (gender == g) null else g }

    fun selectType(t: DiabetesType) { diabetesType = t; typeError = null }

    fun submit() {
        nameError = Validators.required(name, "full name")
        emailError = Validators.email(email)
        passwordError = Validators.password(password)
        ageError = Validators.age(age)
        typeError = if (diabetesType == null) "Choose your diabetes type." else null
        hba1cError = Validators.hba1c(hba1c)
        if (listOf(nameError, emailError, passwordError, ageError, typeError, hba1cError).any { it != null }) {
            error = "Please fix the highlighted fields."
            return
        }

        val profile = PatientProfile(
            age = age.trim().toInt(),
            gender = gender?.name,
            diabetesType = diabetesType!!.name,
            hba1c = hba1c.trim().replace(',', '.').toDoubleOrNull(),
        )
        loading = true
        error = null
        viewModelScope.launch {
            try {
                auth.registerPatient(name.trim(), email.trim(), password, profile)
                done = true
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }
}
