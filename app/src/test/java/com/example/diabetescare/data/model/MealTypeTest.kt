package com.example.diabetescare.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class MealTypeTest {
    @Test fun defaultMealFollowsTimeOfDay() {
        assertEquals(MealType.BREAKFAST, MealType.at(LocalTime.of(7, 30)))
        assertEquals(MealType.LUNCH, MealType.at(LocalTime.of(13, 0)))
        assertEquals(MealType.SNACK, MealType.at(LocalTime.of(16, 30)))
        assertEquals(MealType.DINNER, MealType.at(LocalTime.of(20, 15)))
        assertEquals(MealType.SNACK, MealType.at(LocalTime.of(1, 0)))
    }
}
