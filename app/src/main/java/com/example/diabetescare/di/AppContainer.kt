package com.example.diabetescare.di

import com.example.diabetescare.data.repo.AuthRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

/** Creates shared dependencies once for the whole app. */
class AppContainer {
    val authRepository by lazy { AuthRepository(Firebase.auth, Firebase.firestore) }
}
