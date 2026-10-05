package com.example.diabetescare.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GlucoseClassifierTest {
    @Test fun boundaries() {
        assertEquals(GlucoseStatus.CRITICAL, GlucoseClassifier.classify(53))
        assertEquals(GlucoseStatus.LOW, GlucoseClassifier.classify(54))
        assertEquals(GlucoseStatus.LOW, GlucoseClassifier.classify(69))
        assertEquals(GlucoseStatus.IN_RANGE, GlucoseClassifier.classify(70))
        assertEquals(GlucoseStatus.IN_RANGE, GlucoseClassifier.classify(180))
        assertEquals(GlucoseStatus.HIGH, GlucoseClassifier.classify(181))
        assertEquals(GlucoseStatus.HIGH, GlucoseClassifier.classify(250))
        assertEquals(GlucoseStatus.CRITICAL, GlucoseClassifier.classify(251))
    }

    @Test fun customTargets() {
        assertEquals(GlucoseStatus.HIGH, GlucoseClassifier.classify(150, targetLow = 80, targetHigh = 140))
        assertEquals(GlucoseStatus.LOW, GlucoseClassifier.classify(75, targetLow = 80, targetHigh = 140))
    }

    @Test fun barPositionMatchesDesign() {
        assertEquals(0.097f, GlucoseClassifier.barPosition(70), 0.001f)
        assertEquals(0.452f, GlucoseClassifier.barPosition(180), 0.001f)
        assertEquals(0.277f, GlucoseClassifier.barPosition(126), 0.001f)
        assertEquals(0.03f, GlucoseClassifier.barPosition(20), 0f)
        assertEquals(0.97f, GlucoseClassifier.barPosition(600), 0f)
    }
}
