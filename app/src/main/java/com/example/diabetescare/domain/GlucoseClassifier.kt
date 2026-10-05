package com.example.diabetescare.domain

enum class GlucoseStatus(val label: String) {
    IN_RANGE("Within range"),
    LOW("Below target"),
    HIGH("Above target"),
    CRITICAL("Needs attention"),
}

object GlucoseClassifier {
    /** Clinical alert levels (mg/dL). Readings outside these always need attention. */
    const val CRITICAL_LOW = 54
    const val CRITICAL_HIGH = 250

    fun classify(value: Int, targetLow: Int = 70, targetHigh: Int = 180): GlucoseStatus = when {
        value < CRITICAL_LOW || value > CRITICAL_HIGH -> GlucoseStatus.CRITICAL
        value < targetLow -> GlucoseStatus.LOW
        value > targetHigh -> GlucoseStatus.HIGH
        else -> GlucoseStatus.IN_RANGE
    }

    /** Position on the range bar, 0f..1f. The bar spans 40–350 mg/dL, as in the design. */
    fun barPosition(value: Int): Float = ((value - 40) / 310f).coerceIn(0.03f, 0.97f)
}
