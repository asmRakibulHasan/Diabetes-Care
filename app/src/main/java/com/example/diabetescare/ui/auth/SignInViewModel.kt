package com.example.diabetescare.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.diabetescare.data.model.UserRole
import com.example.diabetescare.data.repo.AuthRepository
import com.example.diabetescare.data.repo.toUserMessage
import kotlinx.coroutines.launch

class SignInViewModel(
    private val auth: AuthRepository,
    initialRole: UserRole,
) : ViewModel() {
    var role by mutableStateOf(initialRole)
    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var emailError by mutableStateOf<String?>(null)
        private set
    var passwordError by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var info by mutableStateOf<String?>(null)
        private set

    /** Set after a successful sign-in; the screen navigates when it changes. */
    var signedInRole by mutableStateOf<UserRole?>(null)
        private set

    fun onEmailChange(v: String) { email = v; emailError = null; error = null; info = null }
    fun onPasswordChange(v: String) { password = v; passwordError = null; error = null }
    fun onRoleChange(r: UserRole) { role = r; error = null }

    fun signIn() {
        emailError = Validators.email(email)
        passwordError = Validators.signInPassword(password)
        if (emailError != null || passwordError != null) return
        launchWithLoading {
            signedInRole = auth.signIn(email.trim(), password, role)
        }
    }

    fun sendPasswordReset() {
        emailError = Validators.email(email)
        if (emailError != null) return
        launchWithLoading {
            auth.sendPasswordReset(email.trim())
            info = "If an account exists for ${email.trim()}, we sent a link to reset the password."
        }
    }

    private fun launchWithLoading(block: suspend () -> Unit) {
        loading = true
        error = null
        info = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                loading = false
            }
        }
    }
}
