package com.example.diabetescare.ui.navigation

import kotlinx.serialization.Serializable

@Serializable object Welcome
@Serializable data class SignIn(val role: String)
@Serializable object PatientRegister
@Serializable object DoctorRegister

// Placeholders until the real home screens are built.
@Serializable object PatientHome
@Serializable object DoctorHome
