package dev.bluehouse.enablevolte

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldTestReportTest {
    @Test
    fun failedRegistrationDoesNotClaimSuccess() {
        val summary = FieldTestReporter.callbackTimelineSummary(false, emptyList())
        assertTrue(summary.contains("注册失败"))
        assertFalse(summary.contains("注册成功"))
        assertTrue(summary.contains("定时轮询"))
    }

    @Test
    fun successfulRegistrationWithoutEventsIsDistinguishedFromFailure() {
        val summary = FieldTestReporter.callbackTimelineSummary(true, emptyList())
        assertTrue(summary.contains("注册成功"))
        assertFalse(summary.contains("注册失败"))
    }

    @Test
    fun capturedEventsArePreserved() {
        assertEquals("+10ms LTE\n+20ms NR", FieldTestReporter.callbackTimelineSummary(true, listOf("+10ms LTE", "+20ms NR")))
    }

    @Test
    fun airtelReportPhysicalMismatchDoesNotInventCellInfoConflict() {
        val warnings = FieldTestReporter.evidenceWarnings(false, false, true)
        assertEquals(1, warnings.size)
        assertTrue(warnings.single().contains("设备全局"))
        assertFalse(warnings.single().contains("冲突或跨 SIM"))
    }

    @Test
    fun dialogReportCellDisagreementsRetainTheirWarning() {
        val warnings = FieldTestReporter.evidenceWarnings(false, true, false)
        assertEquals(1, warnings.size)
        assertTrue(warnings.single().contains("冲突或跨 SIM"))
    }

    @Test
    fun absentCellsAreIncompleteEvidenceRatherThanProvenConflicts() {
        val warnings = FieldTestReporter.evidenceWarnings(true, false, false)
        assertTrue(warnings.single().contains("未暴露"))
        assertFalse(warnings.single().contains("冲突"))
    }

    @Test
    fun independentWarningsRemainSeparateAndCleanEvidenceHasNoWarnings() {
        assertEquals(3, FieldTestReporter.evidenceWarnings(true, true, true).size)
        assertTrue(FieldTestReporter.evidenceWarnings(false, false, false).isEmpty())
    }
}
