package com.mashal.daybook.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SleepCalculatorTest {
    @Test fun calculatesOvernightSleep() {
        assertEquals(480, SleepCalculator.durationMinutes("22:00", "06:00"))
        assertEquals(390, SleepCalculator.durationMinutes("23:30", "06:00"))
    }

    @Test fun rejectsMalformedAndUnrealisticDurations() {
        assertNull(SleepCalculator.durationMinutes("10 PM", "06:00"))
        assertNull(SleepCalculator.durationMinutes("06:00", "06:30"))
        assertNull(SleepCalculator.durationMinutes("06:00", "04:00"))
    }
}
