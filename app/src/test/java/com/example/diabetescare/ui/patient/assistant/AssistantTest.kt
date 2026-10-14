package com.example.diabetescare.ui.patient.assistant

import com.example.diabetescare.data.model.DailyActivity
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.Meal
import com.example.diabetescare.data.model.MealType
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.repo.AssistantException
import com.example.diabetescare.data.repo.AssistantRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Date

class AssistantTest {
    @Test fun readsReplyAndIgnoresExtraFields() {
        val body = """{"choices":[{"message":{"role":"assistant","content":" Hello ","reasoning":"..."},"finish_reason":"stop"}],"usage":{}}"""
        assertEquals("Hello", AssistantRepository.parseReply(body))
    }

    @Test fun cutOffAnswerExplainsItself() {
        val body = """{"choices":[{"message":{"role":"assistant","content":""},"finish_reason":"length"}]}"""
        val e = runCatching { AssistantRepository.parseReply(body) }.exceptionOrNull()
        assertTrue(e is AssistantException)
        assertEquals("The answer got cut off. Try a shorter or narrower question.", e!!.message)
    }

    @Test fun rateLimitIsBusy() {
        assertEquals("The assistant is busy. Try again in a minute.", AssistantRepository.messageForStatus(429))
    }

    @Test fun notConfiguredWithoutKey() {
        assertFalse(AssistantRepository("https://api.groq.com/openai/v1", "m", " ").isConfigured)
        assertTrue(AssistantRepository("https://api.groq.com/openai/v1", "m", "k").isConfigured)
    }

    @Test fun contextSummarisesWithoutPrivateDetails() {
        val now = ZonedDateTime.of(2026, 10, 15, 9, 0, 0, 0, ZoneOffset.UTC)
        fun at(h: Int) = Date.from(now.withHour(h).toInstant())
        val text = patientContext(
            firstName = "Sarah",
            profile = PatientProfile(diabetesType = "TYPE_2", hba1c = 6.7, medication = "Metformin 500 mg"),
            readings = listOf(
                GlucoseReading("a", 212, ReadingType.AFTER_MEAL, at(8)),
                GlucoseReading("b", 110, ReadingType.FASTING, at(7)),
            ),
            meals = listOf(Meal("m", MealType.BREAKFAST, "Oats", at(7))),
            activity = DailyActivity(water = 5, steps = 4200, activeMin = 24),
            now = now,
        )
        assertTrue(text, text.contains("- First name: Sarah"))
        assertTrue(text, text.contains("Diabetes type: Type 2. HbA1c: 6.7%."))
        assertTrue(text, text.contains("2 readings; average 161, highest 212, lowest 110 mg/dL; within range 1, below target 0, above target 1, needs attention 0."))
        assertTrue(text, text.contains("- Thu, 15 Oct · 8:00 AM · After meal · 212 mg/dL"))
        assertTrue(text, text.contains("- Breakfast · Thu, 15 Oct · 7:00 AM · Oats"))
        assertFalse("medication stays out", text.contains("Metformin"))
    }

    @Test fun markdownIsStripped() {
        assertEquals("Average\nYour average was 134 mg/dL.", plainText("## Average\nYour average was **134 mg/dL**."))
    }
}
