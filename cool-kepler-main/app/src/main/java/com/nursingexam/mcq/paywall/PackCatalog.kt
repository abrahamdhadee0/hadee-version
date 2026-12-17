package com.nursingexam.mcq.paywall

import com.nursingexam.mcq.data.QuestionRepository
import com.nursingexam.mcq.model.ExamCategory

/**
 * Pricing config: change it here.
 *
 * The real price people pay is set per product in Google Play Console (Monetize > Products).
 * The app shows Google's own price text when it has it, and falls back to this number
 * only before Google has answered. Keep the two the same.
 */
object PackConfig {
    const val PLACEHOLDER_PRICE_INR = 50
    val placeholderPriceText: String get() = "₹$PLACEHOLDER_PRICE_INR"
}

/** One purchasable pack. [folders] are the test folders in it; the first test of each folder is free. */
data class Pack(
    /** Google Play product id. Must match the product created in Play Console and functions/logic.js. */
    val productId: String,
    val title: String,
    val folders: List<List<ExamCategory>>
) {
    val testCount: Int get() = folders.sumOf { it.size }
    val freeCount: Int get() = folders.count { it.isNotEmpty() }
    val lockedCount: Int get() = testCount - freeCount
}

object PackCatalog {

    /** The six packs. NCLEX (a single test) and anything not listed here stay free. */
    val packs: List<Pack> by lazy {
        val q = QuestionRepository
        listOf(
            Pack(
                "pack_prometric", "Prometric / DHA / HAAD / MOH",
                listOf(q.gulfTestCategories + q.gulf100TestCategories + q.gulf50TestCategories)
            ),
            Pack(
                "pack_rrb", "RRB Nursing Superintendent",
                listOf(q.rrb2026ShiftCategories + q.rrbShiftCategories)
            ),
            Pack(
                "pack_pgi", "PGI Mock Tests",
                listOf(q.pgiPyqCategories, q.pgiChandigarhCategories)
            ),
            Pack(
                "pack_norcet", "NORCET Mock Tests",
                listOf(q.norcetMsnMockCategories, q.norcetNursingFoundationCategories, q.norcetPsychiatricCategories)
            ),
            Pack(
                "pack_subjectwise", "Subject-wise Mock Tests",
                listOf(
                    q.msnMockCategories,
                    q.childHealthNursingPediatricsMockCategories,
                    q.psychiatricMhnMockCategories,
                    q.psychiatricNorcetScenarioCategories,
                    q.nursingFoundationMockCategories,
                    q.communityHealthNursingMockCategories,
                    q.pharmacologyMockCategories,
                    q.anatomyAndPhysiologyMockCategories,
                    q.biochemistryAndNutritionMockCategories,
                    q.microbiologyMockCategories,
                    q.nursingEducationMockCategories,
                    q.nursingManagementLeadershipMockCategories,
                    q.forensicNursingIndianLawsMockCategories,
                    q.obgTestMockCategories,
                    q.nursingResearchStatisticsMockCategories
                )
            ),
            Pack(
                "pack_target_norcet", "TARGET NORCET 1.0 (Prelims)",
                listOf(q.targetNorcetPrelimsCategories)
            )
        )
    }

    private data class Slot(val pack: Pack, val free: Boolean)

    private val slots: Map<String, Slot> by lazy {
        buildMap {
            for (pack in packs) for (folder in pack.folders) folder.forEachIndexed { i, exam ->
                put(exam.id, Slot(pack, free = i == 0))
            }
        }
    }

    /** Position of a test inside its folder, starting at 1 (for the "01, 02, 03" labels). */
    fun numberOf(examId: String): Int? = numbers[examId]

    private val numbers: Map<String, Int> by lazy {
        buildMap {
            for (pack in packs) for (folder in pack.folders) folder.forEachIndexed { i, exam -> put(exam.id, i + 1) }
            QuestionRepository.nclexCategories.forEachIndexed { i, exam -> put(exam.id, i + 1) }
        }
    }

    fun isProductId(id: String): Boolean = packs.any { it.productId == id }

    fun packById(productId: String): Pack? = packs.firstOrNull { it.productId == productId }

    /** The pack a test belongs to, or null for tests that are always free. */
    fun packFor(examId: String): Pack? = slots[examId]?.pack

    fun isFree(examId: String): Boolean = slots[examId]?.free ?: true

    fun isLocked(examId: String, owned: Set<String>): Boolean {
        val slot = slots[examId] ?: return false
        return !slot.free && slot.pack.productId !in owned
    }
}
