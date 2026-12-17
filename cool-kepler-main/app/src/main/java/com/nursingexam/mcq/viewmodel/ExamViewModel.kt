package com.nursingexam.mcq.viewmodel

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nursingexam.mcq.data.QuestionRepository
import com.nursingexam.mcq.model.AppScreen
import com.nursingexam.mcq.model.DomainPerformance
import com.nursingexam.mcq.model.ExamCategory
import com.nursingexam.mcq.model.ExamHistoryEntry
import com.nursingexam.mcq.model.ExamMode
import com.nursingexam.mcq.model.ExamResult
import com.nursingexam.mcq.model.ExamUiState
import com.nursingexam.mcq.model.ProficiencyDomain
import com.nursingexam.mcq.model.Question
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExamViewModel(
    private val saved: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private fun clockMs(): Long = SystemClock.elapsedRealtime()

    /** Wall-clock time the exam must end at (0 = no timer); persisted so a restore keeps the timer honest. */
    private var endWallMs: Long = 0L

    init {
        // Persist the quiz whenever something that matters changes (not on every timer tick).
        viewModelScope.launch {
            _uiState
                .map { s ->
                    SaveKey(
                        quiz = s.screen == AppScreen.QUIZ && s.activeExam != null,
                        exam = s.activeExam, mode = s.selectedMode, questions = s.questions,
                        index = s.currentIndex, answers = s.selectedAnswers,
                        marked = s.markedForReview, visited = s.visitedIndices
                    )
                }
                .distinctUntilChanged()
                .collect { persist(it) }
        }
    }

    private data class SaveKey(
        val quiz: Boolean, val exam: ExamCategory?, val mode: ExamMode, val questions: List<Question>,
        val index: Int, val answers: Map<Int, Int>, val marked: Set<Int>, val visited: Set<Int>
    )

    private fun persist(k: SaveKey) {
        val exam = k.exam
        if (!k.quiz || exam == null) {
            for (key in KEYS) saved.remove<Any>(key)
            return
        }
        saved[K_ID] = exam.id
        saved[K_TITLE] = exam.title
        saved[K_SUBTITLE] = exam.subtitle
        saved[K_DURATION] = exam.durationMinutes
        saved[K_MARKS] = exam.marksPerCorrect
        saved[K_NEG] = exam.negativeMarks
        saved[K_MODE] = k.mode.name
        saved[K_QIDS] = k.questions.map { it.id }.toIntArray()
        saved[K_INDEX] = k.index
        saved[K_ANSWERS] = k.answers.flatMap { listOf(it.key, it.value) }.toIntArray()
        saved[K_MARKED] = k.marked.toIntArray()
        saved[K_VISITED] = k.visited.toIntArray()
        saved[K_END] = endWallMs
    }

    /**
     * Brings back a quiz that was in progress when Android killed the app in the background.
     * Does nothing if a quiz is already on screen (e.g. after rotation).
     */
    fun restoreSavedQuiz(context: Context) {
        if (_uiState.value.activeExam != null) return
        val id = saved.get<String>(K_ID) ?: return
        val qids = saved.get<IntArray>(K_QIDS) ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            val questions = try {
                withContext(Dispatchers.IO) { QuestionRepository.getQuestionsByIds(appContext, qids.toList()) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            // Only restore if every question is still available, so indexes in answers stay valid.
            if (questions.size != qids.size || questions.isEmpty()) {
                for (key in KEYS) saved.remove<Any>(key)
                return@launch
            }
            val exam = ExamCategory(
                id = id,
                title = saved.get<String>(K_TITLE) ?: "Exam",
                subtitle = saved.get<String>(K_SUBTITLE) ?: "",
                durationMinutes = saved.get<Int>(K_DURATION) ?: 0,
                marksPerCorrect = saved.get<Double>(K_MARKS) ?: 1.0,
                negativeMarks = saved.get<Double>(K_NEG) ?: 0.0
            )
            val mode = runCatching { ExamMode.valueOf(saved.get<String>(K_MODE) ?: "") }.getOrDefault(ExamMode.EXAM)
            val flat = saved.get<IntArray>(K_ANSWERS) ?: IntArray(0)
            val answers = (0 until flat.size / 2).associate { flat[it * 2] to flat[it * 2 + 1] }
            val index = (saved.get<Int>(K_INDEX) ?: 0).coerceIn(0, questions.lastIndex)
            val end = saved.get<Long>(K_END) ?: 0L
            endWallMs = end
            val secondsLeftNow = if (end > 0L) secondsLeft(end, System.currentTimeMillis()) else 0
            _uiState.update {
                it.copy(
                    screen = AppScreen.QUIZ,
                    selectedMode = mode,
                    activeExam = exam,
                    questions = questions,
                    currentIndex = index,
                    selectedAnswers = answers,
                    markedForReview = saved.get<IntArray>(K_MARKED)?.toSet() ?: emptySet(),
                    visitedIndices = (saved.get<IntArray>(K_VISITED)?.toSet() ?: emptySet()) + index,
                    remainingSeconds = secondsLeftNow,
                    result = null
                )
            }
            if (mode == ExamMode.EXAM && end > 0L) {
                if (secondsLeftNow <= 0) submitExam() else startTimer(secondsLeftNow)
            }
        }
    }

    private var timerJob: Job? = null
    private var loadJob: Job? = null

    private fun currentSaveKey(): SaveKey = _uiState.value.let { s ->
        SaveKey(
            quiz = s.screen == AppScreen.QUIZ && s.activeExam != null,
            exam = s.activeExam, mode = s.selectedMode, questions = s.questions,
            index = s.currentIndex, answers = s.selectedAnswers, marked = s.markedForReview, visited = s.visitedIndices
        )
    }

    fun setExamMode(mode: ExamMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun dismissLoadError() {
        _uiState.update { it.copy(loadError = null) }
    }

    fun startExam(context: Context, category: ExamCategory) {
        if (loadJob?.isActive == true) return // ignore repeated taps while a test is loading
        timerJob?.cancel()
        val appContext = context.applicationContext
        loadJob = viewModelScope.launch {
            val loadedQuestions = try {
                withContext(Dispatchers.IO) {
                    QuestionRepository.getQuestionsForExam(appContext, category.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }

            if (loadedQuestions.isEmpty()) {
                _uiState.update {
                    it.copy(loadError = "Couldn't load questions for this test. Please try again.")
                }
                return@launch
            }

            endWallMs = 0L // practice mode has no timer; startTimer sets it for timed exams
            _uiState.update {
                it.copy(
                    screen = AppScreen.QUIZ,
                    activeExam = category,
                    questions = loadedQuestions,
                    currentIndex = 0,
                    selectedAnswers = emptyMap(),
                    markedForReview = emptySet(),
                    visitedIndices = setOf(0),
                    remainingSeconds = category.durationMinutes * 60,
                    result = null,
                    loadError = null
                )
            }

            if (_uiState.value.selectedMode == ExamMode.EXAM) {
                startTimer(category.durationMinutes * 60)
            }
        }
    }

    /**
     * Counts down against a fixed deadline (monotonic clock) so the timer does not drift
     * or stall if the device sleeps or the loop is delayed.
     */
    private fun startTimer(totalSeconds: Int) {
        timerJob?.cancel()
        endWallMs = System.currentTimeMillis() + totalSeconds * 1000L
        persist(currentSaveKey())
        val deadline = clockMs() + totalSeconds * 1000L
        timerJob = viewModelScope.launch {
            while (_uiState.value.screen == AppScreen.QUIZ) {
                val left = secondsLeft(deadline, clockMs())
                _uiState.update { if (it.remainingSeconds == left) it else it.copy(remainingSeconds = left) }
                if (left <= 0) {
                    submitExam()
                    return@launch
                }
                delay(250L)
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val state = _uiState.value
        val current = state.currentIndex
        val options = state.questions.getOrNull(current)?.options ?: return
        if (optionIndex !in options.indices) return
        _uiState.update { s ->
            s.copy(selectedAnswers = s.selectedAnswers + (current to optionIndex))
        }
    }

    fun clearResponse() {
        val current = _uiState.value.currentIndex
        _uiState.update { state -> state.copy(selectedAnswers = state.selectedAnswers - current) }
    }

    fun toggleMarkForReview() {
        val current = _uiState.value.currentIndex
        _uiState.update { state ->
            val updated = state.markedForReview.toMutableSet()
            if (current in updated) updated.remove(current) else updated.add(current)
            state.copy(markedForReview = updated)
        }
    }

    fun jumpToQuestion(index: Int) {
        val total = _uiState.value.questions.size
        if (index in 0 until total) {
            _uiState.update { state ->
                state.copy(
                    currentIndex = index,
                    visitedIndices = state.visitedIndices + index
                )
            }
        }
    }

    fun nextQuestion() = jumpToQuestion(_uiState.value.currentIndex + 1)

    fun previousQuestion() = jumpToQuestion(_uiState.value.currentIndex - 1)

    fun submitExam() {
        val state = _uiState.value
        // Only submit once: a double tap, or the timer firing at the same moment, is ignored.
        if (state.screen != AppScreen.QUIZ) return
        val exam = state.activeExam ?: return
        timerJob?.cancel()

        val result = calculateExamResult(
            exam = exam,
            questions = state.questions,
            selectedAnswers = state.selectedAnswers
        )
        val historyEntry = ExamHistoryEntry(
            examId = exam.id,
            examTitle = exam.title,
            score = result.finalScore,
            maxScore = result.maxScore,
            accuracyPercent = result.accuracyPercent,
            timestampMillis = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                screen = AppScreen.RESULT,
                result = result,
                examHistory = listOf(historyEntry) + it.examHistory
            )
        }
    }

    fun returnHome() {
        timerJob?.cancel()
        _uiState.update { it.copy(screen = AppScreen.HOME, activeExam = null) }
    }

    fun openAppOptions() {
        _uiState.update { it.copy(screen = AppScreen.APP_OPTIONS) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val K_ID = "q_exam_id"
        private const val K_TITLE = "q_exam_title"
        private const val K_SUBTITLE = "q_exam_subtitle"
        private const val K_DURATION = "q_exam_duration"
        private const val K_MARKS = "q_exam_marks"
        private const val K_NEG = "q_exam_neg"
        private const val K_MODE = "q_mode"
        private const val K_QIDS = "q_ids"
        private const val K_INDEX = "q_index"
        private const val K_ANSWERS = "q_answers"
        private const val K_MARKED = "q_marked"
        private const val K_VISITED = "q_visited"
        private const val K_END = "q_end_wall_ms"
        private val KEYS = listOf(K_ID, K_TITLE, K_SUBTITLE, K_DURATION, K_MARKS, K_NEG, K_MODE, K_QIDS, K_INDEX, K_ANSWERS, K_MARKED, K_VISITED, K_END)

        /** Whole seconds remaining until [deadlineMs], never negative (rounded up). */
        fun secondsLeft(deadlineMs: Long, nowMs: Long): Int =
            ((deadlineMs - nowMs + 999L) / 1000L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

        private val MANAGEMENT_KEYWORDS = listOf(
            "nurse manager", "head nurse", "nursing supervisor", "unit manager", "charge nurse",
            "delegat", "leadership", "incident report", "malpractice", "negligence",
            "informed consent", "confidentiality", "ethical", "ethics", "scope of practice",
            "float nurse", "floating", "staffing", "performance appraisal", "evaluation",
            "conflict", "chain of command", "accountability", "dnr", "do not resuscitate",
            "hierarchy", "unity of command", "case management", "quality improvement", "triage"
        )

        private val MATERNAL_CHILD_KEYWORDS = listOf(
            "pregnan", "labor ", "labour", "postpartum", "fetal", "placenta", "uterus",
            "uterine", "cervix", "episiotomy", "cesarean", "caesarian", "lochia",
            "newborn", "neonate", "infant", "child ", "pediatric", "toddler",
            "breastfeed", "apgar"
        )

        /** Maps each question into one of the four Prometric nursing proficiency domains. */
        fun classifyProficiencyDomain(question: Question): ProficiencyDomain {
            val s = question.subject.lowercase()
            val t = question.text.lowercase()

            if ("pediatric" in s || "obg" in s || "maternity" in s) {
                return ProficiencyDomain.MATERNAL_CHILD_NURSING
            }
            if ("management" in s) {
                return ProficiencyDomain.NURSING_MANAGEMENT_AND_LEADERSHIP
            }
            if (MANAGEMENT_KEYWORDS.any { it in t }) {
                return ProficiencyDomain.NURSING_MANAGEMENT_AND_LEADERSHIP
            }
            if (MATERNAL_CHILD_KEYWORDS.any { it in t }) {
                return ProficiencyDomain.MATERNAL_CHILD_NURSING
            }
            if ("fundamentals" in s) {
                return ProficiencyDomain.NURSING_FUNDAMENTALS
            }
            if ("medical-surgical" in s ||
                "cardiovascular" in s ||
                "emergency" in s ||
                "pharmacology" in s ||
                "psychiatric" in s ||
                "mental health" in s
            ) {
                return ProficiencyDomain.ADULT_NURSING
            }
            return ProficiencyDomain.NURSING_FUNDAMENTALS
        }

        /** Computes overall score metrics and the four-domain proficiency breakdown. */
        fun calculateExamResult(
            exam: ExamCategory,
            questions: List<Question>,
            selectedAnswers: Map<Int, Int>
        ): ExamResult {
            var correct = 0
            var wrong = 0
            val domainCounts = ProficiencyDomain.entries.associateWith { IntArray(3) } // [correct, wrong, total]

            questions.forEachIndexed { index, question ->
                val domain = classifyProficiencyDomain(question)
                val bucket = domainCounts.getValue(domain)
                bucket[2]++
                val chosen = selectedAnswers[index]
                if (chosen != null) {
                    if (chosen == question.correctOptionIndex) {
                        correct++
                        bucket[0]++
                    } else {
                        wrong++
                        bucket[1]++
                    }
                }
            }

            val total = questions.size
            val unattempted = total - correct - wrong
            val rawScore = (correct * exam.marksPerCorrect) - (wrong * exam.negativeMarks)
            val attempted = correct + wrong
            val accuracy = if (attempted > 0) (correct.toDouble() / attempted) * 100.0 else 0.0

            val breakdown = ProficiencyDomain.entries.map { domain ->
                val bucket = domainCounts.getValue(domain)
                val dCorrect = bucket[0]
                val dWrong = bucket[1]
                val dTotal = bucket[2]
                val pct = if (dTotal > 0) ((dCorrect * 100.0) / dTotal).roundToInt().coerceIn(0, 100) else 0
                DomainPerformance(
                    domain = domain,
                    totalQuestions = dTotal,
                    correctCount = dCorrect,
                    wrongCount = dWrong,
                    unattemptedCount = dTotal - dCorrect - dWrong,
                    percentScore = pct
                )
            }

            return ExamResult(
                totalQuestions = total,
                correctCount = correct,
                wrongCount = wrong,
                unattemptedCount = unattempted,
                finalScore = rawScore,
                maxScore = total * exam.marksPerCorrect,
                accuracyPercent = accuracy,
                domainBreakdown = breakdown
            )
        }
    }
}
