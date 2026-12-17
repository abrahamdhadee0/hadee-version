package com.nursingexam.mcq

import com.nursingexam.mcq.model.ExamHistoryEntry
import com.nursingexam.mcq.model.ExamMode
import com.nursingexam.mcq.ui.TestRowFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestRowFormatTest {
    @Test fun splitsQuestionCountFromTheRestOfTheSubtitle() {
        val p = TestRowFormat.parseSubtitle("100 Unique MCQs • No Negative Marking • Set 3 of 20")
        assertEquals(100, p.questions)
        assertEquals("No Negative Marking · Set 3 of 20", p.rest)
        val q = TestRowFormat.parseSubtitle("60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking")
        assertEquals(60, q.questions)
        assertEquals("Medical-Surgical Nursing · 1/3 Negative Marking", q.rest)
    }

    @Test fun unknownSubtitleIsKeptAsIs() {
        val p = TestRowFormat.parseSubtitle("Previous Year Paper")
        assertNull(p.questions)
        assertEquals("Previous Year Paper", p.rest)
    }

    @Test fun detailLineReadsNaturally() {
        assertEquals("100 questions · 60 min", TestRowFormat.detailLine(100, 60))
        assertEquals("1 question · 5 min", TestRowFormat.detailLine(1, 5))
        assertEquals("45 min", TestRowFormat.detailLine(null, 45))
    }

    @Test fun previousYearAndModeTags() {
        assertTrue(TestRowFormat.isPreviousYear("PGIMER Rohtak 2020", "PYQ • 100 MCQs"))
        assertTrue(TestRowFormat.isPreviousYear("RRB Staff Nurse", "Previous Year 2025"))
        assertFalse(TestRowFormat.isPreviousYear("MSN Mock 4", "50 MCQs"))
        assertEquals("timed", TestRowFormat.modeTag(ExamMode.EXAM))
        assertEquals("practice", TestRowFormat.modeTag(ExamMode.PRACTICE))
    }

    @Test fun doneStatusUsesTheLatestAttemptOfEachTest() {
        val h = listOf(
            ExamHistoryEntry("a", "A", 10.0, 50.0, 20.0, 1000L),
            ExamHistoryEntry("a", "A", 36.0, 50.0, 72.0, 2000L),
            ExamHistoryEntry("b", "B", -2.0, 10.0, 0.0, 500L)
        )
        assertEquals(mapOf("a" to 72, "b" to 0), TestRowFormat.donePercentById(h))
        assertEquals(0, TestRowFormat.percent(5.0, 0.0))
    }

    @Test fun numbersAreTwoDigits() {
        assertEquals("01", TestRowFormat.numberLabel(1))
        assertEquals("12", TestRowFormat.numberLabel(12))
        assertEquals("100", TestRowFormat.numberLabel(100))
    }
}