package com.nursingexam.mcq.model

enum class ExamMode {
    EXAM,     // Timed CBT mode; answers hidden until submission
    PRACTICE  // Untimed study mode; instant answer feedback
}

enum class AppScreen {
    HOME,
    QUIZ,
    RESULT,
    APP_OPTIONS
}

data class ExamCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationMinutes: Int,
    val marksPerCorrect: Double = 1.0,
    val negativeMarks: Double = 0.0
)

data class Question(
    val id: Int,
    val examTags: List<String>, // e.g., ["NORCET", "ALL"]
    val subject: String,        // e.g., "MSN", "OBG", "Pharmacology"
    val text: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val rationale: String = ""
)

enum class ProficiencyDomain(val displayName: String) {
    NURSING_FUNDAMENTALS("Nursing Fundamentals"),
    ADULT_NURSING("Adult Nursing"),
    MATERNAL_CHILD_NURSING("Maternal-Child Nursing"),
    NURSING_MANAGEMENT_AND_LEADERSHIP("Nursing Management and Leadership")
}

data class DomainPerformance(
    val domain: ProficiencyDomain,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val percentScore: Int
)

data class ExamResult(
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val finalScore: Double,
    val maxScore: Double,
    val accuracyPercent: Double,
    val domainBreakdown: List<DomainPerformance> = emptyList()
)

data class ExamHistoryEntry(
    val examId: String,
    val examTitle: String,
    val score: Double,
    val maxScore: Double,
    val accuracyPercent: Double,
    val timestampMillis: Long
)

data class ExamUiState(
    val screen: AppScreen = AppScreen.HOME,
    val selectedMode: ExamMode = ExamMode.EXAM,
    val activeExam: ExamCategory? = null,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(), // questionIndex -> optionIndex
    val markedForReview: Set<Int> = emptySet(),
    val visitedIndices: Set<Int> = setOf(0),
    val remainingSeconds: Int = 0,
    val result: ExamResult? = null,
    val examHistory: List<ExamHistoryEntry> = emptyList(),
    val loadError: String? = null
)
