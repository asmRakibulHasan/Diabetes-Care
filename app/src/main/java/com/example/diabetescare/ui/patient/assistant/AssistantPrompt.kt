package com.example.diabetescare.ui.patient.assistant

import com.example.diabetescare.data.model.DailyActivity
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.Meal
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.repo.enumOr
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.Stats
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.patient.profile.hba1cText
import java.text.NumberFormat
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val SYSTEM_PROMPT = """
You are the Diabetes Assistant inside DiaCare, a diabetes self-care app used by patients.

Help the patient understand their own glucose readings, meals, activity and goals, and answer
general questions about living with diabetes. Use the patient data below when it is relevant,
and never invent readings, meals or numbers that are not in it. Glucose is in mg/dL.

Write in clear, friendly, plain language: two short paragraphs or a few short "- " bullet
points at most. Plain text only: no headings, tables, bold or other formatting.

You are not a doctor. Never diagnose, and never tell the patient to start, stop or change a
medicine or an insulin dose; say their doctor can advise on that. If a reading is below
${GlucoseClassifier.CRITICAL_LOW} or above ${GlucoseClassifier.CRITICAL_HIGH} mg/dL, or the
patient feels unwell (confused, faint, chest pain, vomiting, very thirsty and drowsy), tell them
to follow their care plan and contact their doctor or emergency services now. For a low, mention
15 g of fast-acting sugar and checking again in 15 minutes.
""".trimIndent()

private val asOf = DateTimeFormatter.ofPattern("EEE d MMM yyyy, h:mm a", Locale.ENGLISH)
private const val MAX_READINGS = 30

/**
 * The patient's data the assistant may use, sent with every question. Only the first name is
 * included: no email, surname or medication.
 */
fun patientContext(
    firstName: String,
    profile: PatientProfile,
    readings: List<GlucoseReading>,
    meals: List<Meal>,
    activity: DailyActivity,
    now: ZonedDateTime,
): String {
    val zone: ZoneId = now.zone
    val number = NumberFormat.getIntegerInstance(Locale.ENGLISH)
    val type = enumOr(profile.diabetesType, DiabetesType.TYPE_2).label
    return buildString {
        appendLine("Patient data from the DiaCare app, as of ${now.format(asOf)}:")
        if (firstName.isNotBlank()) appendLine("- First name: $firstName")
        appendLine("- Diabetes type: $type. HbA1c: ${hba1cText(profile.hba1c) ?: "not recorded"}.")
        appendLine("- Target range: ${profile.targetLow}–${profile.targetHigh} mg/dL.")
        appendLine(
            "- Daily goals: ${profile.goalWater} glasses of water, ${number.format(profile.goalSteps)} steps, " +
                "${profile.goalActiveMin} active minutes.",
        )
        appendLine(
            "- Today so far: ${activity.water} glasses of water, ${number.format(activity.steps)} steps, " +
                "${activity.activeMin} active minutes.",
        )
        appendLine()
        val summary = Stats.summary(readings)
        if (summary == null) {
            appendLine("No glucose readings in the last 7 days.")
        } else {
            val counts = readings.groupingBy { GlucoseClassifier.classify(it.value, profile.targetLow, profile.targetHigh) }.eachCount()
            appendLine(
                "Glucose readings, last 7 days: ${readings.size} readings; average ${summary.average}, " +
                    "highest ${summary.highest}, lowest ${summary.lowest} mg/dL; " +
                    GlucoseStatus.entries.joinToString(", ") { "${it.label.lowercase()} ${counts[it] ?: 0}" } + ".",
            )
            readings.sortedByDescending { it.takenAt }.take(MAX_READINGS).forEach { r ->
                appendLine("- ${TimeFormat.shortDateTime(r.takenAt, zone)} · ${r.type.label} · ${r.value} mg/dL")
            }
        }
        appendLine()
        if (meals.isEmpty()) {
            append("No meals logged recently.")
        } else {
            appendLine("Recent meals:")
            append(meals.joinToString("\n") { m -> "- ${m.type.label} · ${TimeFormat.shortDateTime(m.eatenAt, zone)} · ${m.description}" })
        }
    }.trimEnd()
}

/** Strips the Markdown some models add anyway (bold markers, headings), since bubbles show plain text. */
fun plainText(reply: String): String =
    reply.lines().joinToString("\n") { it.replace("**", "").replace("__", "").replace(Regex("^#{1,6}\\s+"), "") }.trim()
