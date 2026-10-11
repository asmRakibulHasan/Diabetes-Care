package com.example.diabetescare.ui.patient.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.DailyActivity
import com.example.diabetescare.data.model.MealType
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.Date

class MealActivityViewModel(
    private val repo: PatientRepository,
    private val uid: String,
) : ViewModel() {
    var mealType by mutableStateOf(MealType.at(LocalTime.now()))
        private set
    var description by mutableStateOf("")
        private set

    /** Today's totals; editable once loaded so a failed load can't overwrite saved values with zeros. */
    var activity by mutableStateOf(DailyActivity())
        private set
    var loaded by mutableStateOf(false)
        private set

    var goals by mutableStateOf(PatientProfile())
        private set

    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** Set after a successful save; the screen moves on and then calls [onSavedHandled]. */
    var saved by mutableStateOf(false)
        private set

    private var day = LocalDate.now()

    init {
        load()
        viewModelScope.launch {
            repo.observeProfile(uid).catch { /* keep the default goals */ }.collect { goals = it }
        }
    }

    fun selectMeal(t: MealType) { mealType = t }

    fun onDescriptionChange(v: String) { description = v.take(DESCRIPTION_MAX); error = null }

    fun setWater(v: Int) { activity = activity.copy(water = v) }
    fun setSteps(v: Int) { activity = activity.copy(steps = v) }
    fun setActiveMin(v: Int) { activity = activity.copy(activeMin = v) }

    fun save() {
        if (!loaded) return
        saving = true
        error = null
        viewModelScope.launch {
            try {
                // The meal is optional: an empty description saves only today's activity.
                if (description.isNotBlank()) repo.addMeal(uid, mealType, description, Date())
                repo.setActivity(uid, day, activity)
                saved = true
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                saving = false
            }
        }
    }

    fun onSavedHandled() {
        saved = false
        description = ""
        mealType = MealType.at(LocalTime.now())
        load() // a new day may have started since the screen opened
    }

    private fun load() {
        loaded = false
        day = LocalDate.now()
        viewModelScope.launch {
            try {
                activity = repo.observeActivity(uid, day).first()
                loaded = true
            } catch (e: Exception) {
                error = e.toUserMessage()
            }
        }
    }

    companion object {
        const val DESCRIPTION_MAX = 300
        val WATER_RANGE = 0..30
        val STEPS_RANGE = 0..100_000
        val ACTIVE_RANGE = 0..1_440
    }
}
