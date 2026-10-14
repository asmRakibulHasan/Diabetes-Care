package com.example.diabetescare.ui.patient.assistant

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.repo.AssistantRepository
import com.example.diabetescare.data.repo.ChatMessage
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Date

/** One chat bubble. */
data class Bubble(val fromUser: Boolean, val text: String)

/** The chat lives here only (no Firestore), so leaving the screen clears it. */
class AssistantViewModel(
    private val patients: PatientRepository,
    private val assistant: AssistantRepository,
    private val uid: String,
) : ViewModel() {
    val configured = assistant.isConfigured
    val startedAt = Date()
    val messages = mutableStateListOf<Bubble>()

    var input by mutableStateOf("")
    var firstName by mutableStateOf("")
        private set
    var sending by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            firstName = runCatching { patients.observeName(uid).first().substringBefore(' ') }.getOrDefault("")
        }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        messages += Bubble(fromUser = true, text = text)
        input = ""
        error = null
        sending = true
        viewModelScope.launch {
            try {
                val history = messages.takeLast(MAX_HISTORY).map {
                    ChatMessage(if (it.fromUser) "user" else "assistant", it.text.take(MAX_CHARS))
                }
                val system = ChatMessage("system", SYSTEM_PROMPT + "\n\n" + loadContext())
                messages += Bubble(fromUser = false, text = plainText(assistant.reply(listOf(system) + history)))
            } catch (e: Exception) {
                // Put the unanswered question back in the box so it can be sent again.
                messages.removeAt(messages.lastIndex)
                if (input.isBlank()) input = text
                error = e.toUserMessage()
            } finally {
                sending = false
            }
        }
    }

    /** The patient's last 7 days, fresh for every question; the chat still works if it can't be read. */
    private suspend fun loadContext(): String = runCatching {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val since = Date.from(today.minusDays(6).atStartOfDay(zone).toInstant())
        patientContext(
            firstName = firstName,
            profile = patients.observeProfile(uid).first(),
            readings = patients.observeReadingsSince(uid, since).first(),
            meals = patients.observeRecentMeals(uid, RECENT_MEALS).first(),
            activity = patients.observeActivity(uid, today).first(),
            now = ZonedDateTime.now(zone),
        )
    }.getOrDefault("The patient's data couldn't be loaded right now; answer generally.")

    private companion object {
        const val MAX_HISTORY = 10 // messages replayed for context; keeps requests small
        const val MAX_CHARS = 2000
        const val RECENT_MEALS = 5L
    }
}
