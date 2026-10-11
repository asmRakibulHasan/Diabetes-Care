package com.example.diabetescare.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {
    @Test fun email() {
        assertNull(Validators.email("sarah.khan@mail.com"))
        assertNull(Validators.email("  a@b.co  "))
        assertNotNull(Validators.email(""))
        assertNotNull(Validators.email("sarah"))
        assertNotNull(Validators.email("sarah@mail"))
    }

    @Test fun password() {
        assertNotNull(Validators.password(""))
        assertNotNull(Validators.password("12345"))
        assertNull(Validators.password("123456"))
    }

    @Test fun age() {
        assertNotNull(Validators.age(""))
        assertNotNull(Validators.age("0"))
        assertNull(Validators.age("1"))
        assertNull(Validators.age("120"))
        assertNotNull(Validators.age("121"))
    }

    @Test fun hba1cIsOptionalButBounded() {
        assertNull(Validators.hba1c(""))
        assertNull(Validators.hba1c("6.7"))
        assertNull(Validators.hba1c("6,7"))
        assertNotNull(Validators.hba1c("2.9"))
        assertNotNull(Validators.hba1c("20.1"))
        assertNotNull(Validators.hba1c("abc"))
    }

    @Test fun phoneIsOptional() {
        assertNull(Validators.phone(""))
        assertNull(Validators.phone("+880 1712 345678"))
        assertNotNull(Validators.phone("12ab"))
    }

    @Test fun years() {
        assertNotNull(Validators.years(""))
        assertNull(Validators.years("0"))
        assertNull(Validators.years("70"))
        assertNotNull(Validators.years("71"))
    }

    @Test fun targetRangeNeedsFromBelowTo() {
        assertEquals(null to null, Validators.targetRange("70", "180"))
        assertNotNull(Validators.targetRange("", "180").first)
        assertNotNull(Validators.targetRange("40", "180").first)
        assertNotNull(Validators.targetRange("70", "350").second)
        assertEquals(null to "Must be above From.", Validators.targetRange("140", "120"))
    }

    @Test fun glucoseIsWholeNumberWithinMeterRange() {
        assertNotNull(Validators.glucose(""))
        assertNotNull(Validators.glucose("abc"))
        assertNotNull(Validators.glucose("19"))
        assertNull(Validators.glucose("20"))
        assertNull(Validators.glucose("126"))
        assertNull(Validators.glucose("600"))
        assertNotNull(Validators.glucose("601"))
    }
}
