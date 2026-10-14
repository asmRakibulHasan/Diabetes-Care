package com.example.diabetescare.ui.doctor.account

import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.model.Weekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoursRowsTest {
    private fun doctor(vararg open: Weekday, start: Int = 9, end: Int = 17) =
        DoctorProfile(workingDays = Weekday.entries.associate { it.name to (it in open) }, startHour = start, endHour = end)

    @Test fun weekdaysAndWeekendAsInTheDesign() {
        val d = doctor(Weekday.MONDAY, Weekday.TUESDAY, Weekday.WEDNESDAY, Weekday.THURSDAY, Weekday.FRIDAY)
        assertEquals(
            listOf(HoursRow("Monday – Friday", "9:00 AM – 5:00 PM"), HoursRow("Saturday – Sunday", null)),
            hoursRows(d),
        )
    }

    @Test fun singleDaysStandAlone() {
        val d = doctor(Weekday.MONDAY, Weekday.WEDNESDAY, start = 10, end = 14)
        assertEquals(
            listOf(
                HoursRow("Monday", "10:00 AM – 2:00 PM"),
                HoursRow("Tuesday", null),
                HoursRow("Wednesday", "10:00 AM – 2:00 PM"),
                HoursRow("Thursday – Sunday", null),
            ),
            hoursRows(d),
        )
    }

    @Test fun hoursMustFitOneAppointment() {
        val form = HoursForm(doctor(Weekday.MONDAY))
        form.startHour = 9; form.endHour = 10 // 60 min < 90-minute slot
        assertFalse(form.validate())
        form.endHour = 11
        assertTrue(form.validate())
        form.days[Weekday.MONDAY] = false
        assertFalse(form.validate())
        assertEquals("Choose at least one working day.", form.error)
    }
}
