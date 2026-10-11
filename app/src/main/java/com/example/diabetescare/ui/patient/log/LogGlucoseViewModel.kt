package com.example.diabetescare.ui.patient.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.ui.auth.Validators
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date

class LogGlucoseViewModel(
    private val repo: PatientRepository,
    private val uid: String,
) : ViewModel() {
    var value by mutableStateOf("")
        private set
    var type by mutableStateOf<ReadingType?>(null)
        private set

    /** Null means "now": the rows show the current date and time until the user picks one. */
    var date by mutableStateOf<LocalDate?>(null)
        private set
    var time by mutableStateOf<LocalTime?>(null)
        private set
    var note by mutableStateOf("")
        private set

    var valueError by mutableStateOf<String?>(null)
        private set
    var typeError by mutableStateOf<String?>(null)
        private set
    var timeError by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var targetLow by mutableStateOf(PatientProfile().targetLow)
        private set
    var targetHigh by mutableStateOf(PatientProfile().targetHigh)
        private set

    /** Id of the reading just saved; the screen opens the result when it's set. */
    var savedId by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            repo.observeProfile(uid).catch { /* keep the default target */ }.collect {
                targetLow = it.targetLow
                targetHigh = it.targetHigh
            }
        }
    }

    fun onValueChange(v: String) {
        value = v.filter(Char::isDigit).take(3)
        valueError = null
        error = null
    }

    fun selectType(t: ReadingType) { type = t; typeError = null }

    fun selectDate(d: LocalDate) { date = d; timeError = null }

    fun selectTime(t: LocalTime) { time = t; timeError = null }

    fun updateNote(n: String) { note = n.trim().take(NOTE_MAX) }

    fun save() {
        valueError = Validators.glucose(value)
        typeError = if (type == null) "Choose a reading type." else null
        val takenAt = takenAt()
        timeError = if (takenAt.isAfter(LocalDateTime.now())) "This time hasn’t happened yet." else null
        if (valueError != null || typeError != null || timeError != null) return

        loading = true
        error = null
        viewModelScope.launch {
            try {
                val at = Date.from(takenAt.atZone(ZoneId.systemDefault()).toInstant())
                savedId = repo.addReading(uid, value.trim().toInt(), type!!, at, note.ifBlank { null })
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }

    /** Called once the screen has moved on, so the form is fresh next time. */
    fun onSavedHandled() {
        savedId = null
        value = ""
        type = null
        date = null
        time = null
        note = ""
    }

    /** Keeps seconds for "now" so two readings in the same minute still sort in the order they were taken. */
    private fun takenAt(): LocalDateTime {
        val now = LocalDateTime.now()
        return LocalDateTime.of(date ?: now.toLocalDate(), time ?: now.toLocalTime())
    }

    companion object {
        const val NOTE_MAX = 200
    }
}
