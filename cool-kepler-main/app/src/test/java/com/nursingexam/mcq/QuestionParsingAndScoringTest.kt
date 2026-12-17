package com.nursingexam.mcq

import com.nursingexam.mcq.data.QuestionRepository
import com.nursingexam.mcq.model.ExamCategory
import com.nursingexam.mcq.model.Question
import com.nursingexam.mcq.viewmodel.ExamViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionParsingAndScoringTest {

    @Test
    fun parsesStandardSchema() {
        val json = """[{"id":1,"examTags":["A"],"subject":"MSN","text":"Q?","options":["a","b"],"correctOptionIndex":1}]"""
        val q = QuestionRepository.parseJsonQuestions(json).single()
        assertEquals("Q?", q.text)
        assertEquals(listOf("A"), q.examTags)
        assertEquals(1, q.correctOptionIndex)
    }

    @Test
    fun parsesAlternateSchemasUsedByBundledData() {
        // `question` + `tags`, no subject
        val tags = """[{"id":2,"question":"Q?","options":["a","b","c"],"correctOptionIndex":0,"tags":["subject_x"]}]"""
        val a = QuestionRepository.parseJsonQuestions(tags, "file_name").single()
        assertEquals("Q?", a.text)
        assertTrue("subject_x" in a.examTags && "file_name" in a.examTags)
        assertEquals("General", a.subject)

        // `examTag` string
        val tag = """[{"id":3,"question":"Q?","options":["a","b"],"correctOptionIndex":1,"subject":"OBG","examTag":"T1"}]"""
        assertTrue("T1" in QuestionRepository.parseJsonQuestions(tag).single().examTags)

        // `category` string
        val cat = """[{"id":4,"question":"Q?","options":["a","b"],"correctOptionIndex":1,"category":"TARGET_NORCET_SET_1"}]"""
        assertTrue("TARGET_NORCET_SET_1" in QuestionRepository.parseJsonQuestions(cat).single().examTags)
    }

    @Test
    fun skipsBadQuestionsWithoutDroppingTheRest() {
        val json = """[
          {"id":1,"examTags":["A"],"subject":"S","text":"ok","options":["a","b"],"correctOptionIndex":0},
          {"id":2,"examTags":["A"],"subject":"S","text":"empty option","options":["a",""],"correctOptionIndex":0},
          {"id":3,"examTags":["A"],"subject":"S","text":"bad index","options":["a","b"],"correctOptionIndex":5},
          {"id":4,"examTags":["A"],"subject":"S","options":["a","b"],"correctOptionIndex":0},
          {"id":5,"examTags":["A"],"subject":"S","text":"ok too","options":["a","b"],"correctOptionIndex":1}
        ]"""
        assertEquals(listOf(1, 5), QuestionRepository.parseJsonQuestions(json).map { it.id })
    }

    private fun q(correct: Int, subject: String = "MSN") =
        Question(id = correct, examTags = emptyList(), subject = subject, text = "q", options = listOf("a", "b", "c", "d"), correctOptionIndex = correct)

    private val exam = ExamCategory("E", "Exam", "", 10, marksPerCorrect = 1.0, negativeMarks = 0.25)

    @Test
    fun scoringCountsCorrectWrongAndSkipped() {
        val questions = listOf(q(0), q(1), q(2), q(3))
        // Q0 correct, Q1 wrong, Q2 skipped, Q3 correct
        val r = ExamViewModel.calculateExamResult(exam, questions, mapOf(0 to 0, 1 to 0, 3 to 3))
        assertEquals(2, r.correctCount)
        assertEquals(1, r.wrongCount)
        assertEquals(1, r.unattemptedCount)
        assertEquals(1.75, r.finalScore, 1e-9)
        assertEquals(4.0, r.maxScore, 1e-9)
        assertEquals(200.0 / 3.0, r.accuracyPercent, 1e-9)
    }

    @Test
    fun scoringHandlesEmptyQuestionList() {
        val r = ExamViewModel.calculateExamResult(exam, emptyList(), emptyMap())
        assertEquals(0, r.totalQuestions)
        assertEquals(0.0, r.finalScore, 1e-9)
        assertEquals(0.0, r.accuracyPercent, 1e-9)
    }

    @Test
    fun answersForIndexesOutsideTheQuestionListAreIgnored() {
        val r = ExamViewModel.calculateExamResult(exam, listOf(q(0)), mapOf(0 to 0, 7 to 1))
        assertEquals(1, r.correctCount)
        assertEquals(0, r.wrongCount)
    }

    @Test
    fun secondsLeftCountsDownAndNeverGoesNegative() {
        assertEquals(60, ExamViewModel.secondsLeft(deadlineMs = 60_000, nowMs = 0))
        assertEquals(60, ExamViewModel.secondsLeft(deadlineMs = 60_000, nowMs = 1))   // rounds up
        assertEquals(59, ExamViewModel.secondsLeft(deadlineMs = 60_000, nowMs = 1_000))
        assertEquals(1, ExamViewModel.secondsLeft(deadlineMs = 60_000, nowMs = 59_999))
        assertEquals(0, ExamViewModel.secondsLeft(deadlineMs = 60_000, nowMs = 60_000))
        assertEquals(0, ExamViewModel.secondsLeft(deadlineMs = 60_000, nowMs = 90_000))
    }
}