package com.nursingexam.mcq.ui

import com.nursingexam.mcq.model.ExamHistoryEntry
import com.nursingexam.mcq.model.ExamMode

/** Small text helpers for the test lists. Pure functions, so they are unit-tested. */
object TestRowFormat {

    data class Parsed(val questions: Int?, val rest: String)

    private val LEADING_COUNT = Regex("""^\s*([\d,]+)\s+(?:Unique\s+)?MCQs?\b\s*(?:[•·]\s*)?(.*)$""", RegexOption.IGNORE_CASE)

    /** "100 Unique MCQs • No Negative Marking • Set 3 of 20" -> 100 + "No Negative Marking · Set 3 of 20". */
    fun parseSubtitle(subtitle: String): Parsed {
        val m = LEADING_COUNT.matchEntire(subtitle.trim())
            ?: return Parsed(null, subtitle.replace(" • ", " · "))
        val n = m.groupValues[1].replace(",", "").toIntOrNull()
        return Parsed(n, m.groupValues[2].replace(" • ", " · ").trim())
    }

    fun detailLine(questions: Int?, minutes: Int): String = buildString {
        if (questions != null) append(if (questions == 1) "1 question" else "$questions questions").append(" · ")
        append("$minutes min")
    }

    fun isPreviousYear(title: String, subtitle: String): Boolean =
        Regex("""previous year|\bpyq\b""", RegexOption.IGNORE_CASE).containsMatchIn("$title $subtitle")

    fun modeTag(mode: ExamMode): String = if (mode == ExamMode.EXAM) "timed" else "practice"

    fun percent(score: Double, max: Double): Int =
        if (max > 0) Math.round((score / max * 100).coerceIn(0.0, 100.0)).toInt() else 0

    /** Latest attempt per test, as a whole percent, for the "done 72%" status. */
    fun donePercentById(history: List<ExamHistoryEntry>): Map<String, Int> =
        history.groupBy { it.examId }.mapValues { (_, list) ->
            val latest = list.maxByOrNull { it.timestampMillis }!!
            percent(latest.score, latest.maxScore)
        }

    fun numberLabel(n: Int): String = n.toString().padStart(2, '0')
}
