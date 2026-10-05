package com.example.diabetescare.di

import com.example.diabetescare.data.repo.AuthRepository
import com.example.diabetescare.data.repo.DemoDataSeeder
import com.example.diabetescare.data.repo.PatientRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

/** Creates shared dependencies once for the whole app. */
class AppContainer {
    val authRepository by lazy { AuthRepository(Firebase.auth, Firebase.firestore) }
    val patientRepository by lazy { PatientRepository(Firebase.firestore) }
    val demoDataSeeder by lazy { DemoDataSeeder(Firebase.firestore) }
}
