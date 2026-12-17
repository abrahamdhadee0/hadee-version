enum class AiQuestionFormat(val label: String) {
    SCENARIO_BASED("Scenario-based MCQs"),
    ONE_LINER("One-liner MCQs"),
    CLINICAL_CASE("Clinical case-based MCQs"),
    IMAGE_BASED("Image-based MCQs"),
    APPLICATION_BASED("Application-based MCQs"),
    CONCEPTUAL("Conceptual MCQs"),
    DIFFICULT_ADVANCED("Difficult and advanced MCQs"),
    PREVIOUS_EXAM_STYLE("Previous-examination-style MCQs"),
    ASSERTION_REASONING("Assertion and reasoning questions"),
    MULTIPLE_RESPONSE("Multiple-response questions"),
    MATCH_FOLLOWING("Match-the-following questions"),
    PRIORITIZATION("Prioritization and nursing intervention")
}

enum class AiDifficulty(val label: String) {
    EASY("Easy"),
    MODERATE("Moderate"),
    DIFFICULT("Difficult"),
    EXPERT("Expert")
}

data class AiMcqItem(
    val number: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val correctOptionLetter: String,
    val detailedRationale: String,
    val whyOthersIncorrect: List<String> = emptyList(),
    val importantExamPoints: String = "",
    val clinicalApplication: String = "",
    val reference: String = "",
    val subject: String = "Nursing",
    val difficulty: String = "Moderate",
    val format: String = "Scenario-based"
)

data class AiSolveResult(
    val question: String,
    val options: List<String>,
    val correctOptionLetter: String,
    val correctIndex: Int,
    val detailedRationale: String,
    val whyOthersIncorrect: List<String>,
    val conceptualExplanation: String,
    val importantExamPoints: String,
    val clinicalCorrelation: String,
    val reference: String,
    val isAmbiguous: Boolean = false,
    val ambiguityNote: String = ""
)

data class AiResearchSource(
    val title: String,
    val url: String,
    val snippet: String = ""
)

data class AiResearchResult(
    val query: String,
    val summary: String,
    val sources: List<AiResearchSource> = emptyList(),
    val searchGrounded: Boolean = false
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val mcqs: List<AiMcqItem> = emptyList(),
    val solveResult: AiSolveResult? = null,
    val researchResult: AiResearchResult? = null,
    val errorMessage: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiUiState(
    val isLoading: Boolean = false,
    val loadingLabel: String = "",
    val geminiConfigured: Boolean = false,
    val googleSearchConfigured: Boolean = false,
    val remainingQuota: Int = 100,
    val messages: List<AiChatMessage> = emptyList(),
    val lastGeneratedMcqs: List<AiMcqItem> = emptyList(),
    val savedQuestions: List<AiMcqItem> = emptyList(),
    val errorBanner: String? = null
)

