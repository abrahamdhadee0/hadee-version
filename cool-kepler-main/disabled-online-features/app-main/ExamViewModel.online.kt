package com.nursingexam.mcq.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nursingexam.mcq.data.AuthRepository
import com.nursingexam.mcq.data.AuthResult
import com.nursingexam.mcq.data.BackendClient
import com.nursingexam.mcq.data.OtpDispatchResult
import com.nursingexam.mcq.data.QuestionRepository
import com.nursingexam.mcq.model.AiChatMessage
import com.nursingexam.mcq.model.AiMcqItem
import com.nursingexam.mcq.model.AiResearchResult
import com.nursingexam.mcq.model.AiResearchSource
import com.nursingexam.mcq.model.AiSolveResult
import com.nursingexam.mcq.model.AppScreen
import com.nursingexam.mcq.model.DomainPerformance
import com.nursingexam.mcq.model.ExamCategory
import com.nursingexam.mcq.model.ExamHistoryEntry
import com.nursingexam.mcq.model.ExamMode
import com.nursingexam.mcq.model.ExamResult
import com.nursingexam.mcq.model.ExamUiState
import com.nursingexam.mcq.model.ProficiencyDomain
import com.nursingexam.mcq.model.Question
import com.nursingexam.mcq.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExamViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var loadJob: Job? = null

    fun dismissLoadError() {
        _uiState.update { it.copy(loadError = null) }
    }

    fun setExamMode(mode: ExamMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun startExam(context: Context, category: ExamCategory) {
        if (loadJob?.isActive == true) return // ignore repeated taps while a test is loading
        timerJob?.cancel()
        val appContext = context.applicationContext
        loadJob = viewModelScope.launch {
            val loadedQuestions = try {
                withContext(Dispatchers.IO) {
                    QuestionRepository.getQuestionsForExamRemoteOrLocal(appContext, category.id)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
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
                startTimer()
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.remainingSeconds > 0 && _uiState.value.screen == AppScreen.QUIZ) {
                delay(1000L)
                _uiState.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
            }
            if (_uiState.value.screen == AppScreen.QUIZ && _uiState.value.remainingSeconds == 0) {
                submitExam()
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val current = _uiState.value.currentIndex
        _uiState.update { state ->
            val updated = state.selectedAnswers.toMutableMap()
            updated[current] = optionIndex
            state.copy(selectedAnswers = updated)
        }
    }

    fun clearResponse() {
        val current = _uiState.value.currentIndex
        _uiState.update { state ->
            val updated = state.selectedAnswers.toMutableMap()
            updated.remove(current)
            state.copy(selectedAnswers = updated)
        }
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
        timerJob?.cancel()
        val state = _uiState.value
        // Only submit once: a double tap, or the timer firing at the same moment, is ignored.
        if (state.screen != AppScreen.QUIZ) return
        val exam = state.activeExam ?: return

        val result = calculateExamResult(
            exam = exam,
            questions = state.questions,
            selectedAnswers = state.selectedAnswers
        )

        _uiState.update {
            val historyEntry = ExamHistoryEntry(
                examId = exam.id,
                examTitle = exam.title,
                score = result.finalScore,
                maxScore = result.maxScore,
                accuracyPercent = result.accuracyPercent,
                timestampMillis = System.currentTimeMillis()
            )
            it.copy(
                screen = AppScreen.RESULT,
                result = result,
                examHistory = listOf(historyEntry) + it.examHistory
            )
        }

        val elapsedSeconds = (exam.durationMinutes * 60 - state.remainingSeconds).coerceAtLeast(0)
        val idempotencyKey = UUID.randomUUID().toString()
        viewModelScope.launch(Dispatchers.IO) {
            BackendClient.submitExamAttempt(
                examId = exam.id,
                selectedAnswers = state.selectedAnswers,
                durationSeconds = elapsedSeconds,
                marksPerCorrect = exam.marksPerCorrect,
                negativeMarks = exam.negativeMarks,
                idempotencyKey = idempotencyKey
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

    fun updateUserProfile(profile: UserProfile) {
        _uiState.update { it.copy(userProfile = profile) }
    }

    fun restoreSession(context: Context) {
        // Only restore from the login screen; after rotation this must not kick the user out of a quiz.
        if (_uiState.value.screen != AppScreen.AUTH) return
        val active = AuthRepository.getActiveSession(context)
        if (active != null) {
            _uiState.update {
                it.copy(
                    screen = AppScreen.HOME,
                    userProfile = active
                )
            }
        }
    }

    fun registerUser(
        context: Context,
        name: String,
        phone: String,
        email: String,
        password: String,
        onResult: (String?) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AuthRepository.register(appContext, name, phone, email, password)
            }
            when (res) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(screen = AppScreen.HOME, userProfile = res.profile)
                    }
                    onResult(null)
                }
                is AuthResult.Error -> onResult(res.message)
            }
        }
    }

    fun loginWithPassword(
        context: Context,
        identifier: String,
        password: String,
        onResult: (String?) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AuthRepository.loginWithPassword(appContext, identifier, password)
            }
            when (res) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(screen = AppScreen.HOME, userProfile = res.profile)
                    }
                    onResult(null)
                }
                is AuthResult.Error -> onResult(res.message)
            }
        }
    }

    fun sendOtp(
        context: Context,
        identifier: String,
        onResult: (OtpDispatchResult) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AuthRepository.sendOtp(appContext, identifier)
            }
            onResult(res)
        }
    }

    fun loginWithOtp(
        context: Context,
        identifier: String,
        otp: String,
        onResult: (String?) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AuthRepository.loginWithOtp(appContext, identifier, otp)
            }
            when (res) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(screen = AppScreen.HOME, userProfile = res.profile)
                    }
                    onResult(null)
                }
                is AuthResult.Error -> onResult(res.message)
            }
        }
    }

    fun logout(context: Context? = null) {
        timerJob?.cancel()
        val phone = _uiState.value.userProfile.phone
        val appContext = context?.applicationContext
        _uiState.value = ExamUiState(screen = AppScreen.AUTH)
        viewModelScope.launch(Dispatchers.IO) {
            AuthRepository.logout(appContext, phoneOverride = phone)
        }
    }

    fun openAiAssistant(context: Context) {
        // Strictly block unauthenticated access to the AI module
        val phone = _uiState.value.userProfile.phone
        if (_uiState.value.screen == AppScreen.AUTH || phone.isBlank()) {
            _uiState.update { it.copy(screen = AppScreen.AUTH) }
            return
        }
        _uiState.update { it.copy(screen = AppScreen.AI_ASSISTANT) }
        refreshAiStatus(context)
    }

    fun refreshAiStatus(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank() || phone.isBlank()) return@launch

            val res = BackendClient.getAiJson("/api/v1/ai/status", token, phone, deviceId)
            if (res != null && res.statusCode in 200..299) {
                val gemini = res.body.optBoolean("geminiConfigured", false)
                val search = res.body.optBoolean("googleSearchConfigured", false)
                val quota = res.body.optInt("remainingQuota", 100)
                _uiState.update { state ->
                    state.copy(
                        aiState = state.aiState.copy(
                            geminiConfigured = gemini,
                            googleSearchConfigured = search,
                            remainingQuota = quota
                        )
                    )
                }
            }
        }
    }

    fun clearAiError() {
        _uiState.update { it.copy(aiState = it.aiState.copy(errorBanner = null)) }
    }

    fun clearAiChat() {
        _uiState.update { it.copy(aiState = it.aiState.copy(messages = emptyList(), errorBanner = null)) }
    }

    fun saveAiMcq(context: Context, item: AiMcqItem) {
        _uiState.update { state ->
            val current = state.aiState.savedQuestions
            if (current.any { it.question == item.question }) state
            else state.copy(aiState = state.aiState.copy(savedQuestions = listOf(item) + current))
        }
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank() || phone.isBlank()) return@launch
            val payload = JSONObject().apply {
                put("subject", item.subject)
                put("question", item.question)
                put("options", JSONArray(item.options))
                put("correctIndex", item.correctIndex)
                put("detailedRationale", item.detailedRationale)
                put("whyOthersIncorrect", JSONArray(item.whyOthersIncorrect))
                put("importantExamPoints", item.importantExamPoints)
                put("clinicalApplication", item.clinicalApplication)
                put("reference", item.reference)
            }
            BackendClient.postAiJson("/api/v1/ai/saved-questions", payload, token, phone, deviceId)
        }
    }

    fun removeSavedAiMcq(index: Int) {
        _uiState.update { state ->
            val updated = state.aiState.savedQuestions.toMutableList()
            if (index in updated.indices) updated.removeAt(index)
            state.copy(aiState = state.aiState.copy(savedQuestions = updated))
        }
    }

    fun startCustomAiMockTest(
        title: String,
        aiMcqs: List<AiMcqItem>,
        durationMinutes: Int,
        negativeMarks: Double
    ) {
        if (aiMcqs.isEmpty()) return
        timerJob?.cancel()
        val mappedQuestions = aiMcqs.mapIndexed { idx, item ->
            val rationaleBuilder = buildString {
                if (item.detailedRationale.isNotBlank()) {
                    append(item.detailedRationale)
                }
                if (item.importantExamPoints.isNotBlank()) {
                    append("\n\nExam Points: ").append(item.importantExamPoints)
                }
                if (item.reference.isNotBlank()) {
                    append("\nRef: ").append(item.reference)
                }
            }
            Question(
                id = 900000 + idx,
                examTags = listOf("AI_MOCK"),
                subject = item.subject.ifBlank { "Nursing" },
                text = item.question,
                options = item.options,
                correctOptionIndex = item.correctIndex.coerceIn(0, (item.options.size - 1).coerceAtLeast(0)),
                rationale = rationaleBuilder
            )
        }
        val category = ExamCategory(
            id = "ai_mock_${System.currentTimeMillis()}",
            title = title.ifBlank { "AI Custom Mock Test" },
            subtitle = "${mappedQuestions.size} AI Questions • $durationMinutes min",
            durationMinutes = durationMinutes.coerceAtLeast(5),
            marksPerCorrect = 1.0,
            negativeMarks = negativeMarks
        )
        _uiState.update {
            it.copy(
                screen = AppScreen.QUIZ,
                selectedMode = ExamMode.EXAM,
                activeExam = category,
                questions = mappedQuestions,
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                markedForReview = emptySet(),
                visitedIndices = setOf(0),
                remainingSeconds = category.durationMinutes * 60,
                result = null
            )
        }
        startTimer()
    }

    fun generateAiMcqs(
        context: Context,
        subject: String,
        topic: String,
        subtopic: String = "",
        count: Int = 10,
        difficulty: String = "Moderate",
        examType: String = "NORCET / AIIMS Nursing Officer",
        format: String = "Scenario-based MCQs",
        includeRationales: Boolean = true,
        includeReferences: Boolean = true,
        customInstructions: String = ""
    ) {
        val userPrompt = "Generate $count $difficulty $format on $topic ($subject) for $examType"
        appendAiUserMessage(userPrompt)
        _uiState.update {
            it.copy(
                aiState = it.aiState.copy(
                    isLoading = true,
                    loadingLabel = "Generating $count $difficulty MCQs...",
                    errorBanner = null
                )
            )
        }

        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank()) {
                postAiError("Session token missing. Please log out and log in again.")
                return@launch
            }

            val payload = JSONObject().apply {
                put("subject", subject)
                put("topic", topic)
                put("subtopic", subtopic)
                put("count", count)
                put("difficulty", difficulty)
                put("examType", examType)
                put("format", format)
                put("includeRationales", includeRationales)
                put("includeReferences", includeReferences)
                put("customInstructions", customInstructions)
            }

            val res = BackendClient.postAiJson("/api/v1/ai/generate-mcqs", payload, token, phone, deviceId, 60000)
            if (res == null) {
                postAiError("Unable to reach AI backend at ${BackendClient.baseUrl}. Ensure the backend server is running.")
                return@launch
            }
            if (res.statusCode !in 200..299) {
                postAiError(res.body.optString("error", "Failed to generate MCQs (${res.statusCode})"))
                return@launch
            }

            val mcqs = parseAiMcqArray(res.body.optJSONArray("questions"))
            val remaining = res.body.optInt("remainingQuota", _uiState.value.aiState.remainingQuota)
            val replyMsg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Generated ${mcqs.size} $difficulty MCQs on $topic ($examType).",
                mcqs = mcqs
            )
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        isLoading = false,
                        loadingLabel = "",
                        remainingQuota = remaining,
                        lastGeneratedMcqs = mcqs,
                        messages = state.aiState.messages + replyMsg
                    )
                )
            }
        }
    }

    fun solveAiMcq(context: Context, questionText: String, additionalContext: String = "") {
        appendAiUserMessage("Solve MCQ:\n$questionText")
        _uiState.update {
            it.copy(aiState = it.aiState.copy(isLoading = true, loadingLabel = "Analyzing options & clinical rationale...", errorBanner = null))
        }
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank()) {
                postAiError("Session token missing. Please log out and log in again.")
                return@launch
            }
            val payload = JSONObject().apply {
                put("questionText", questionText)
                put("context", additionalContext)
            }
            val res = BackendClient.postAiJson("/api/v1/ai/solve-mcq", payload, token, phone, deviceId, 45000)
            if (res == null) {
                postAiError("Unable to reach AI backend at ${BackendClient.baseUrl}.")
                return@launch
            }
            if (res.statusCode !in 200..299) {
                postAiError(res.body.optString("error", "Failed to solve MCQ"))
                return@launch
            }
            val solObj = res.body.optJSONObject("solution") ?: JSONObject()
            val whyArr = solObj.optJSONArray("whyOthersIncorrect")
            val optsArr = solObj.optJSONArray("options")
            val solution = AiSolveResult(
                question = solObj.optString("question", questionText),
                options = List(optsArr?.length() ?: 0) { optsArr!!.getString(it) },
                correctOptionLetter = solObj.optString("correctOptionLetter", ""),
                correctIndex = solObj.optInt("correctIndex", 0),
                detailedRationale = solObj.optString("detailedRationale", ""),
                whyOthersIncorrect = List(whyArr?.length() ?: 0) { whyArr!!.getString(it) },
                conceptualExplanation = solObj.optString("conceptualExplanation", ""),
                importantExamPoints = solObj.optString("importantExamPoints", ""),
                clinicalCorrelation = solObj.optString("clinicalCorrelation", ""),
                reference = solObj.optString("reference", ""),
                isAmbiguous = solObj.optBoolean("isAmbiguous", false),
                ambiguityNote = solObj.optString("ambiguityNote", "")
            )
            val remaining = res.body.optInt("remainingQuota", _uiState.value.aiState.remainingQuota)
            val msg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Solved MCQ — Correct Answer: ${solution.correctOptionLetter}",
                solveResult = solution
            )
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        isLoading = false,
                        loadingLabel = "",
                        remainingQuota = remaining,
                        messages = state.aiState.messages + msg
                    )
                )
            }
        }
    }

    fun scanAiQuestions(
        context: Context,
        imageBase64: String? = null,
        mimeType: String = "image/jpeg",
        documentText: String? = null,
        instructions: String = ""
    ) {
        appendAiUserMessage(
            if (imageBase64 != null) "Scanned question image for Vision AI analysis"
            else "Uploaded document for question extraction"
        )
        _uiState.update {
            it.copy(aiState = it.aiState.copy(isLoading = true, loadingLabel = "Scanning & extracting questions with Vision AI...", errorBanner = null))
        }
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank()) {
                postAiError("Session token missing. Please log out and log in again.")
                return@launch
            }
            val payload = JSONObject().apply {
                if (!imageBase64.isNullOrBlank()) {
                    put("imageBase64", imageBase64)
                    put("mimeType", mimeType)
                }
                if (!documentText.isNullOrBlank()) put("documentText", documentText)
                if (instructions.isNotBlank()) put("instructions", instructions)
            }
            val res = BackendClient.postAiJson("/api/v1/ai/scan", payload, token, phone, deviceId, 60000)
            if (res == null) {
                postAiError("Unable to reach AI backend at ${BackendClient.baseUrl}.")
                return@launch
            }
            if (res.statusCode !in 200..299) {
                postAiError(res.body.optString("error", "Scan failed"))
                return@launch
            }

            val unclear = res.body.optBoolean("unclearImage", false)
            val remaining = res.body.optInt("remainingQuota", _uiState.value.aiState.remainingQuota)
            if (unclear) {
                val clarify = res.body.optString("clarificationMessage", "Image is unclear. Please capture it again.")
                val msg = AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = clarify
                )
                _uiState.update { state ->
                    state.copy(aiState = state.aiState.copy(isLoading = false, loadingLabel = "", remainingQuota = remaining, messages = state.aiState.messages + msg))
                }
                return@launch
            }

            val mcqs = parseAiMcqArray(res.body.optJSONArray("questions"))
            val visualArr = res.body.optJSONArray("detectedVisualElements")
            val visuals = List(visualArr?.length() ?: 0) { visualArr!!.getString(it) }
            val summaryText = buildString {
                append("Extracted and solved ${mcqs.size} question(s).")
                if (visuals.isNotEmpty()) {
                    append("\nDetected visuals: ${visuals.joinToString(", ")}")
                }
            }
            val msg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = summaryText,
                mcqs = mcqs
            )
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        isLoading = false,
                        loadingLabel = "",
                        remainingQuota = remaining,
                        lastGeneratedMcqs = if (mcqs.isNotEmpty()) mcqs else state.aiState.lastGeneratedMcqs,
                        messages = state.aiState.messages + msg
                    )
                )
            }
        }
    }

    fun liveAiResearch(context: Context, query: String, focus: String = "") {
        appendAiUserMessage("Live Research: $query")
        _uiState.update {
            it.copy(aiState = it.aiState.copy(isLoading = true, loadingLabel = "Searching latest clinical guidelines & references...", errorBanner = null))
        }
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank()) {
                postAiError("Session token missing. Please log out and log in again.")
                return@launch
            }
            val payload = JSONObject().apply {
                put("query", query)
                if (focus.isNotBlank()) put("focus", focus)
            }
            val res = BackendClient.postAiJson("/api/v1/ai/research", payload, token, phone, deviceId, 45000)
            if (res == null) {
                postAiError("Unable to reach AI backend at ${BackendClient.baseUrl}.")
                return@launch
            }
            if (res.statusCode !in 200..299) {
                postAiError(res.body.optString("error", "Research failed"))
                return@launch
            }
            val rObj = res.body.optJSONObject("research") ?: JSONObject()
            val sArr = rObj.optJSONArray("sources")
            val sources = List(sArr?.length() ?: 0) { i ->
                val s = sArr!!.getJSONObject(i)
                AiResearchSource(
                    title = s.optString("title", ""),
                    url = s.optString("url", ""),
                    snippet = s.optString("snippet", "")
                )
            }
            val research = AiResearchResult(
                query = rObj.optString("query", query),
                summary = rObj.optString("summary", ""),
                sources = sources,
                searchGrounded = rObj.optBoolean("searchGrounded", false)
            )
            val remaining = res.body.optInt("remainingQuota", _uiState.value.aiState.remainingQuota)
            val msg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = research.summary,
                researchResult = research
            )
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        isLoading = false,
                        loadingLabel = "",
                        remainingQuota = remaining,
                        messages = state.aiState.messages + msg
                    )
                )
            }
        }
    }

    fun sendAiChat(context: Context, message: String) {
        val clean = message.trim()
        if (clean.isBlank()) return
        appendAiUserMessage(clean)
        _uiState.update {
            it.copy(aiState = it.aiState.copy(isLoading = true, loadingLabel = "AI Nursing Assistant is thinking...", errorBanner = null))
        }
        val appContext = context.applicationContext
        val historySnap = _uiState.value.aiState.messages.takeLast(6)
        viewModelScope.launch(Dispatchers.IO) {
            val token = AuthRepository.getSessionToken(appContext)
            val phone = _uiState.value.userProfile.phone
            val deviceId = AuthRepository.getDeviceId(appContext)
            if (token.isBlank()) {
                postAiError("Session token missing. Please log out and log in again.")
                return@launch
            }
            val histArr = JSONArray()
            historySnap.forEach { m ->
                histArr.put(JSONObject().apply {
                    put("role", if (m.isUser) "user" else "assistant")
                    put("text", m.text.take(500))
                })
            }
            val payload = JSONObject().apply {
                put("message", clean)
                put("history", histArr)
            }
            val res = BackendClient.postAiJson("/api/v1/ai/chat", payload, token, phone, deviceId, 45000)
            if (res == null) {
                postAiError("Unable to reach AI backend at ${BackendClient.baseUrl}.")
                return@launch
            }
            if (res.statusCode !in 200..299) {
                postAiError(res.body.optString("error", "Chat request failed"))
                return@launch
            }
            val reply = res.body.optString("reply", "")
            val remaining = res.body.optInt("remainingQuota", _uiState.value.aiState.remainingQuota)
            val msg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = reply
            )
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        isLoading = false,
                        loadingLabel = "",
                        remainingQuota = remaining,
                        messages = state.aiState.messages + msg
                    )
                )
            }
        }
    }

    private fun appendAiUserMessage(text: String) {
        val msg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = text
        )
        _uiState.update { state ->
            state.copy(aiState = state.aiState.copy(messages = state.aiState.messages + msg))
        }
    }

    private fun postAiError(error: String) {
        _uiState.update { state ->
            state.copy(
                aiState = state.aiState.copy(
                    isLoading = false,
                    loadingLabel = "",
                    errorBanner = error
                )
            )
        }
    }

    private fun parseAiMcqArray(arr: JSONArray?): List<AiMcqItem> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val opts = obj.optJSONArray("options")
            val why = obj.optJSONArray("whyOthersIncorrect")
            AiMcqItem(
                number = obj.optInt("number", i + 1),
                question = obj.optString("question", ""),
                options = List(opts?.length() ?: 0) { opts!!.getString(it) },
                correctIndex = obj.optInt("correctIndex", 0),
                correctOptionLetter = obj.optString("correctOptionLetter", "A"),
                detailedRationale = obj.optString("detailedRationale", ""),
                whyOthersIncorrect = List(why?.length() ?: 0) { why!!.getString(it) },
                importantExamPoints = obj.optString("importantExamPoints", ""),
                clinicalApplication = obj.optString("clinicalApplication", ""),
                reference = obj.optString("reference", ""),
                subject = obj.optString("subject", "Nursing"),
                difficulty = obj.optString("difficulty", "Moderate"),
                format = obj.optString("format", "Scenario-based")
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    companion object {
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
                val dUnattempted = dTotal - dCorrect - dWrong
                val pct = if (dTotal > 0) ((dCorrect * 100.0) / dTotal).roundToInt().coerceIn(0, 100) else 0
                DomainPerformance(
                    domain = domain,
                    totalQuestions = dTotal,
                    correctCount = dCorrect,
                    wrongCount = dWrong,
                    unattemptedCount = dUnattempted,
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
