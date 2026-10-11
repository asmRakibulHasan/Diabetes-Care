package com.example.diabetescare.ui.patient.reminders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.ui.auth.Validators
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Name for a reminder at [hour], so it stays right when the time changes. */
fun reminderName(hour: Int): String = when (hour) {
    in 4..11 -> "Morning check"
    in 12..16 -> "Afternoon check"
    in 17..20 -> "Evening check"
    else -> "Bedtime check"
}

/**
 * Edits are a draft until [save]: reminders (new ones have an empty id), deletions,
 * the target range and the daily goals are written together.
 */
class RemindersViewModel(
    private val repo: PatientRepository,
    private val uid: String,
) : ViewModel() {
    var reminders by mutableStateOf(emptyList<Reminder>())
        private set
    private var deletedIds by mutableStateOf(emptySet<String>())

    var targetLow by mutableStateOf("")
        private set
    var targetHigh by mutableStateOf("")
        private set
    var lowError by mutableStateOf<String?>(null)
        private set
    var highError by mutableStateOf<String?>(null)
        private set

    var water by mutableIntStateOf(0)
    var steps by mutableIntStateOf(0)
    var activeMin by mutableIntStateOf(0)

    var loaded by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var saved by mutableStateOf(false)
        private set

    private data class Snapshot(
        val reminders: List<Reminder>,
        val deleted: Set<String>,
        val low: String,
        val high: String,
        val water: Int,
        val steps: Int,
        val activeMin: Int,
    )
    private var original: Snapshot? = null
    private fun snapshot() = Snapshot(reminders, deletedIds, targetLow, targetHigh, water, steps, activeMin)

    /** True when there are changes that Back would throw away. */
    val dirty: Boolean get() = loaded && !saved && snapshot() != original

    init {
        viewModelScope.launch {
            try {
                val profile = repo.observeProfile(uid).first()
                reminders = repo.observeReminders(uid).first().sortedByTime()
                targetLow = profile.targetLow.toString()
                targetHigh = profile.targetHigh.toString()
                water = profile.goalWater
                steps = profile.goalSteps
                activeMin = profile.goalActiveMin
                original = snapshot()
                loaded = true
            } catch (e: Exception) {
                error = e.toUserMessage()
            }
        }
    }

    fun toggle(index: Int) {
        reminders = reminders.toMutableList().also { it[index] = it[index].copy(enabled = !it[index].enabled) }
    }

    /** Adds a reminder ([index] null) or changes the one at [index]. */
    fun upsert(index: Int?, hour: Int, minute: Int, type: ReadingType) {
        val name = reminderName(hour)
        reminders = if (index == null) {
            reminders + Reminder("", name, hour, minute, type, enabled = true)
        } else {
            reminders.toMutableList().also { it[index] = it[index].copy(name = name, hour = hour, minute = minute, readingType = type) }
        }.sortedByTime()
    }

    fun delete(index: Int) {
        val r = reminders[index]
        if (r.id.isNotEmpty()) deletedIds = deletedIds + r.id
        reminders = reminders.filterIndexed { i, _ -> i != index }
    }

    fun onTargetLowChange(v: String) { targetLow = v.filter(Char::isDigit).take(3); lowError = null }
    fun onTargetHighChange(v: String) { targetHigh = v.filter(Char::isDigit).take(3); highError = null }

    fun save() {
        if (!loaded) return
        val (low, high) = Validators.targetRange(targetLow, targetHigh)
        lowError = low
        highError = high
        if (low != null || high != null) {
            error = "Please fix the target range."
            return
        }
        saving = true
        error = null
        viewModelScope.launch {
            try {
                repo.saveRemindersAndGoals(
                    uid, reminders, deletedIds,
                    targetLow.trim().toInt(), targetHigh.trim().toInt(),
                    water, steps, activeMin,
                )
                saved = true
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                saving = false
            }
        }
    }

    companion object {
        val WATER_GOAL = 1..30
        val STEPS_GOAL = 500..50_000
        val ACTIVE_GOAL = 5..300
    }
}

private fun List<Reminder>.sortedByTime() = sortedBy { it.hour * 60 + it.minute }
