package com.example.diabetescare.ui.patient.reminders

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderNameTest {
    @Test fun nameFollowsTimeOfDay() {
        assertEquals("Morning check", reminderName(7))
        assertEquals("Afternoon check", reminderName(13))
        assertEquals("Evening check", reminderName(20))
        assertEquals("Bedtime check", reminderName(22))
        assertEquals("Bedtime check", reminderName(1))
    }
}
