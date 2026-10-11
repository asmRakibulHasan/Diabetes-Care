package com.example.diabetescare.ui.patient.result

import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.NextCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ResultContentTest {
    private val evening = Reminder("r1", "Evening check", 19, 30, ReadingType.BEFORE_MEAL, enabled = true)

    @Test fun inRangeMentionsNextCheck() {
        val today = resultContent(126, GlucoseStatus.IN_RANGE, NextCheck(evening, LocalTime.of(19, 30), isTomorrow = false))
        assertTrue(today.tip.endsWith("Your next check is at 7:30 PM."))
        assertEquals(ResultAction.DONE, today.primary)

        val tomorrow = resultContent(126, GlucoseStatus.IN_RANGE, NextCheck(evening, LocalTime.of(7, 0), isTomorrow = true))
        assertTrue(tomorrow.tip.endsWith("Your next check is tomorrow at 7:00 AM."))

        val none = resultContent(126, GlucoseStatus.IN_RANGE, null)
        assertTrue(none.tip.endsWith("medication."))
    }

    @Test fun highAndLowOfferReminders() {
        assertEquals(ResultAction.REMIND_2H, resultContent(212, GlucoseStatus.HIGH, null).primary)
        assertEquals(ResultAction.REMIND_15M, resultContent(62, GlucoseStatus.LOW, null).primary)
    }

    @Test fun criticalPointsToDoctorWithAdviceForTheDirection() {
        val high = resultContent(312, GlucoseStatus.CRITICAL, null)
        assertEquals(ResultAction.CONTACT_DOCTOR, high.primary)
        assertEquals(listOf(ResultAction.ASK_AI, ResultAction.CLOSE), high.secondary)
        assertTrue(high.tip.contains("this high"))

        assertTrue(resultContent(48, GlucoseStatus.CRITICAL, null).tip.contains("fast-acting sugar"))
    }
}
