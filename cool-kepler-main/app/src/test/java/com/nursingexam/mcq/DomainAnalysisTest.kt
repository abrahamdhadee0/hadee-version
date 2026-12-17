package com.nursingexam.mcq

import com.nursingexam.mcq.model.ExamCategory
import com.nursingexam.mcq.model.ProficiencyDomain
import com.nursingexam.mcq.model.Question
import com.nursingexam.mcq.viewmodel.ExamViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class DomainAnalysisTest {

    private fun q(id: Int, subject: String, text: String, correct: Int = 0) = Question(
        id = id,
        examTags = listOf("PROMETRIC"),
        subject = subject,
        text = text,
        options = listOf("A", "B", "C", "D"),
        correctOptionIndex = correct
    )

    @Test
    fun calculatesDomainProficiencyAndPreservesOverallScorecard() {
        val exam = ExamCategory(
            id = "PROMETRIC",
            title = "Prometric Nursing",
            subtitle = "Test",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.0
        )

        val questions = listOf(
            // Fundamentals: 2 total, 1 correct, 1 unattempted -> 50%
            q(1, "Fundamentals of Nursing", "Normal adult respiratory rate?", correct = 1),
            q(2, "Infection Control & Community", "Standard handwashing duration?", correct = 0),
            // Adult Nursing: 4 total, 3 correct, 1 wrong -> 75%
            q(3, "Medical-Surgical Nursing", "Left-sided heart failure symptom?", correct = 2),
            q(4, "Pharmacology", "Antidote for heparin overdose?", correct = 0),
            q(5, "Cardiovascular Nursing", "ECG change in hyperkalemia?", correct = 3),
            q(6, "Mental Health Nursing", "Therapeutic communication technique?", correct = 1),
            // Maternal-Child Nursing: 2 total, 2 correct -> 100%
            q(7, "OBG Nursing", "Fundal height at 16 weeks gestation?", correct = 1),
            q(8, "Pediatric Nursing", "Preferred infant IM site?", correct = 2),
            // Nursing Management and Leadership: 2 total (1 direct subject + 1 keyword), 0 correct -> 0%
            q(9, "Nursing Management & Leadership", "Transformational leadership trait?", correct = 0),
            q(10, "Fundamentals of Nursing", "The nurse manager delegates a task to an LPN.", correct = 1)
        )

        val selected = mapOf(
            0 to 1, // Fund correct
            // 1 skipped
            2 to 2, // Adult correct
            3 to 0, // Adult correct
            4 to 3, // Adult correct
            5 to 0, // Adult wrong
            6 to 1, // Mat-Child correct
            7 to 2, // Mat-Child correct
            8 to 2  // Mgmt wrong
            // 9 skipped
        )

        val result = ExamViewModel.calculateExamResult(exam, questions, selected)

        assertEquals(10, result.totalQuestions)
        assertEquals(6, result.correctCount)
        assertEquals(2, result.wrongCount)
        assertEquals(2, result.unattemptedCount)
        assertEquals(6.0, result.finalScore, 0.001)
        assertEquals(75.0, result.accuracyPercent, 0.001)

        val byDomain = result.domainBreakdown.associateBy { it.domain }
        assertEquals(4, result.domainBreakdown.size)

        val fund = byDomain.getValue(ProficiencyDomain.NURSING_FUNDAMENTALS)
        assertEquals(2, fund.totalQuestions)
        assertEquals(1, fund.correctCount)
        assertEquals(50, fund.percentScore)

        val adult = byDomain.getValue(ProficiencyDomain.ADULT_NURSING)
        assertEquals(4, adult.totalQuestions)
        assertEquals(3, adult.correctCount)
        assertEquals(75, adult.percentScore)

        val maternalChild = byDomain.getValue(ProficiencyDomain.MATERNAL_CHILD_NURSING)
        assertEquals(2, maternalChild.totalQuestions)
        assertEquals(2, maternalChild.correctCount)
        assertEquals(100, maternalChild.percentScore)

        val mgmt = byDomain.getValue(ProficiencyDomain.NURSING_MANAGEMENT_AND_LEADERSHIP)
        assertEquals(2, mgmt.totalQuestions)
        assertEquals(0, mgmt.correctCount)
        assertEquals(1, mgmt.wrongCount)
        assertEquals(1, mgmt.unattemptedCount)
        assertEquals(0, mgmt.percentScore)
    }
}
