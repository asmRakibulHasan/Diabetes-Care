package com.example.diabetescare.ui.patient.profile

import com.example.diabetescare.data.model.PatientProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileTextTest {
    @Test fun sharedWithListsDoctorsWithTitle() {
        assertEquals("Shared with Dr. Sarah Ahmed. You can stop sharing at any time.", sharedWithText(listOf("Sarah Ahmed")))
        assertEquals(
            "Shared with Dr. Sarah Ahmed and Dr. Karim. You can stop sharing at any time.",
            sharedWithText(listOf("Sarah Ahmed", "Dr. Karim")),
        )
        assertEquals(
            "Shared with Dr. A, Dr. B and Dr. C. You can stop sharing at any time.",
            sharedWithText(listOf("A", "B", "C")),
        )
    }

    @Test fun sharedWithNoDoctorsYet() {
        assertEquals("No doctors yet. Doctors you book with will be able to view it.", sharedWithText(emptyList()))
    }

    @Test fun goalsMatchDesign() {
        assertEquals("8 glasses · 7,000 steps · 30 min", goalsText(PatientProfile()))
        assertEquals("1 glass · 500 steps · 5 min", goalsText(PatientProfile(goalWater = 1, goalSteps = 500, goalActiveMin = 5)))
    }

    @Test fun hba1cOneDecimal() {
        assertEquals("6.7%", hba1cText(6.7))
        assertEquals("7.0%", hba1cText(7.0))
        assertNull(hba1cText(null))
    }
}
