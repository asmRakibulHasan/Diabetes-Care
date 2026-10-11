package com.example.diabetescare.ui.patient.doctors

import com.example.diabetescare.data.model.DoctorCategory
import com.example.diabetescare.data.model.DoctorProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterDoctorsTest {
    private val sarah = DoctorProfile(id = "1", name = "Dr. Sarah Ahmed", specialization = "Endocrinologist", category = "DIABETES_SPECIALIST", clinicName = "City Clinic")
    private val nadia = DoctorProfile(id = "2", name = "Dr. Nadia Rahman", specialization = "General physician", category = "GENERAL_PHYSICIAN", clinicName = "Green Life")
    private val all = listOf(sarah, nadia)

    @Test fun categoryAndSearchCombine() {
        assertEquals(all, filterDoctors(all, "", null))
        assertEquals(listOf(nadia), filterDoctors(all, "", DoctorCategory.GENERAL_PHYSICIAN))
        assertEquals(listOf(sarah), filterDoctors(all, "endo", null))
        assertEquals(listOf(nadia), filterDoctors(all, " green ", null))
        assertEquals(emptyList<DoctorProfile>(), filterDoctors(all, "sarah", DoctorCategory.NUTRITIONIST))
    }
}
