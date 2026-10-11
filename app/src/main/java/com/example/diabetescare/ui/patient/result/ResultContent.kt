package com.example.diabetescare.ui.patient.result

import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.NextCheck
import com.example.diabetescare.domain.TimeFormat

/** What each button on the Result screen does. */
enum class ResultAction(val label: String) {
    DONE("Done"),
    REMIND_2H("Remind me in 2 hours"),
    REMIND_15M("Remind me in 15 minutes"),
    CONTACT_DOCTOR("Contact doctor"),
    ASK_AI("Ask AI"),
    CLOSE("Close"),
}

/** The words and buttons for one reading's result; copy follows the design's four states. */
data class ResultContent(
    val message: String,
    val tip: String,
    val advice: String,
    val primary: ResultAction,
    val secondary: List<ResultAction>,
)

fun resultContent(value: Int, status: GlucoseStatus, nextCheck: NextCheck?): ResultContent = when (status) {
    GlucoseStatus.IN_RANGE -> ResultContent(
        message = "Your glucose is within your target range.",
        tip = "Keep following your usual meals, activity and medication." + nextCheck.sentence(),
        advice = "Questions about this reading? Ask the AI assistant or contact your doctor.",
        primary = ResultAction.DONE,
        secondary = listOf(ResultAction.ASK_AI, ResultAction.CONTACT_DOCTOR),
    )
    GlucoseStatus.HIGH -> ResultContent(
        message = "Your glucose is higher than your recommended range.",
        tip = "Drink some water and follow the plan your doctor gave you. Check again in 2 hours.",
        advice = "If it stays high, ask the AI assistant for tips or contact your doctor.",
        primary = ResultAction.REMIND_2H,
        secondary = listOf(ResultAction.ASK_AI, ResultAction.CONTACT_DOCTOR),
    )
    GlucoseStatus.LOW -> ResultContent(
        message = "Your glucose is lower than your target range.",
        tip = "Have 15 g of fast-acting sugar, like half a glass of fruit juice. Then check again in 15 minutes.",
        advice = "If it stays low or you feel unwell, contact your doctor.",
        primary = ResultAction.REMIND_15M,
        secondary = listOf(ResultAction.ASK_AI, ResultAction.CONTACT_DOCTOR),
    )
    GlucoseStatus.CRITICAL -> ResultContent(
        message = "Your reading requires attention.",
        // The design only shows a very high example; a very low reading needs sugar first.
        tip = if (value < GlucoseClassifier.CRITICAL_LOW) {
            "Have 15 g of fast-acting sugar now, like half a glass of fruit juice, and check again in 15 minutes. " +
                "If it stays this low or you feel unwell, contact your doctor or local emergency services."
        } else {
            "Check again now to confirm. If it stays this high or you feel unwell, contact your doctor or local emergency services."
        },
        advice = "You can also ask the AI assistant what to do next.",
        primary = ResultAction.CONTACT_DOCTOR,
        secondary = listOf(ResultAction.ASK_AI, ResultAction.CLOSE),
    )
}

private fun NextCheck?.sentence(): String = when {
    this == null -> ""
    isTomorrow -> " Your next check is tomorrow at ${TimeFormat.time(time)}."
    else -> " Your next check is at ${TimeFormat.time(time)}."
}
