package com.example.diabetescare.data.repo

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Turns Firebase exceptions into short messages a user can act on. */
fun Throwable.toUserMessage(): String = when (this) {
    is WrongRoleException ->
        "This account is registered as a ${actualRole.label}. Switch to ${actualRole.label.replaceFirstChar { it.uppercase() }} to sign in."
    is IncompleteAccountException -> "This account isn't fully set up. Please create the account again."
    is FirebaseAuthUserCollisionException -> "This email is already registered. Try signing in."
    is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
    is FirebaseAuthInvalidUserException,
    is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
    is FirebaseNetworkException -> "No internet connection. Check your connection and try again."
    is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Couldn't save your profile: the database refused access."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "No internet connection. Check your connection and try again."
        else -> "Couldn't reach the database. Please try again."
    }
    else -> "Something went wrong. Please try again."
}
