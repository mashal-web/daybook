package com.mashal.daybook.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DaybookValidationTest {
    @Test fun optionalDateAllowsBlankAndValidIsoDate() {
        assertTrue(DaybookValidation.isValidOptionalDate(""))
        assertTrue(DaybookValidation.isValidOptionalDate("2026-12-05"))
    }

    @Test fun optionalDateRejectsInvalidAndNonIsoDates() {
        assertFalse(DaybookValidation.isValidOptionalDate("2026-02-30"))
        assertFalse(DaybookValidation.isValidOptionalDate("05/12/2026"))
    }

    @Test fun plannerAllowsNoTimesOrChronologicalRange() {
        assertTrue(DaybookValidation.isValidTimeRange("", ""))
        assertTrue(DaybookValidation.isValidTimeRange("09:00", "10:30"))
    }

    @Test fun plannerRejectsPartialMalformedAndReversedTimes() {
        assertFalse(DaybookValidation.isValidTimeRange("09:00", ""))
        assertFalse(DaybookValidation.isValidTimeRange("9 AM", "10:00"))
        assertFalse(DaybookValidation.isValidTimeRange("11:00", "10:00"))
        assertFalse(DaybookValidation.isValidTimeRange("09:00", "09:00"))
    }
}
