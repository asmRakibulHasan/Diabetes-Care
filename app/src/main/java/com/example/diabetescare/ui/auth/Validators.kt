package com.example.diabetescare.ui.auth

/** Form checks. Each returns an error message, or null when the value is fine. */
object Validators {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE = Regex("^\\+?[0-9 ()-]{7,20}$")

    fun required(value: String, field: String): String? =
        if (value.isBlank()) "Enter your $field." else null

    fun email(value: String): String? = when {
        value.isBlank() -> "Enter your email."
        !EMAIL.matches(value.trim()) -> "Enter a valid email, like you@example.com."
        else -> null
    }

    fun password(value: String): String? = when {
        value.isEmpty() -> "Enter a password."
        value.length < 6 -> "Use at least 6 characters."
        else -> null
    }

    fun signInPassword(value: String): String? =
        if (value.isEmpty()) "Enter your password." else null

    fun age(value: String): String? {
        val n = value.trim().toIntOrNull() ?: return if (value.isBlank()) "Enter your age." else "Enter a whole number."
        return if (n in 1..120) null else "Enter an age between 1 and 120."
    }

    /** HbA1c is optional; when given it must be a plausible percentage. */
    fun hba1c(value: String): String? {
        if (value.isBlank()) return null
        val n = value.trim().replace(',', '.').toDoubleOrNull() ?: return "Enter a number, like 6.7."
        return if (n in 3.0..20.0) null else "Enter a value between 3 and 20 %."
    }

    fun phone(value: String): String? =
        if (value.isBlank() || PHONE.matches(value.trim())) null else "Enter a valid phone number."

    /** A blood glucose reading in mg/dL; meters show roughly 20–600. */
    fun glucose(value: String): String? {
        val n = value.trim().toIntOrNull() ?: return if (value.isBlank()) "Enter your reading." else "Enter a whole number."
        return if (n in GLUCOSE_MIN..GLUCOSE_MAX) null else "Enter a value between $GLUCOSE_MIN and $GLUCOSE_MAX mg/dL."
    }

    const val GLUCOSE_MIN = 20
    const val GLUCOSE_MAX = 600

    /**
     * The patient's target range: From 50–150, To 100–300 mg/dL, and From below To.
     * Returns the errors for (From, To).
     */
    fun targetRange(low: String, high: String): Pair<String?, String?> {
        fun check(v: String, range: IntRange): String? {
            val n = v.trim().toIntOrNull() ?: return if (v.isBlank()) "Enter a value." else "Enter a whole number."
            return if (n in range) null else "Use ${range.first}–${range.last}."
        }
        val lowError = check(low, 50..150)
        val highError = check(high, 100..300)
            ?: if (lowError == null && high.trim().toInt() <= low.trim().toInt()) "Must be above From." else null
        return lowError to highError
    }

    fun years(value: String): String? {
        val n = value.trim().toIntOrNull() ?: return if (value.isBlank()) "Enter your years of experience." else "Enter a whole number."
        return if (n in 0..70) null else "Enter a number between 0 and 70."
    }
}
