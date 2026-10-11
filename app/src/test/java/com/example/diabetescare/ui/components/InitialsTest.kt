package com.example.diabetescare.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsTest {
    @Test fun initialsIgnoreTitle() {
        assertEquals("SA", initialsOf("Dr. Sarah Ahmed"))
        assertEquals("AK", initialsOf("Ayesha Karim"))
        assertEquals("M", initialsOf("Mahmud"))
    }
}
