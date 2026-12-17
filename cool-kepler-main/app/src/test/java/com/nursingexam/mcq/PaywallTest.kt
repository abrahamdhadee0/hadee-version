package com.nursingexam.mcq

import com.nursingexam.mcq.data.QuestionRepository
import com.nursingexam.mcq.paywall.AccessViewModel
import com.nursingexam.mcq.paywall.PackCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PaywallTest {

    @Test fun thereAreExactlySixPacks() {
        assertEquals(
            listOf("pack_prometric", "pack_rrb", "pack_pgi", "pack_norcet", "pack_subjectwise", "pack_target_norcet"),
            PackCatalog.packs.map { it.productId }
        )
        PackCatalog.packs.forEach { assertTrue("${it.productId} has tests", it.testCount > 0) }
    }

    @Test fun appAndServerAgreeOnProductIds() {
        // The server file is checked in next to the app; the two lists must never drift apart.
        val server = listOf("../functions/logic.js", "functions/logic.js").map(::File).first { it.exists() }.readText()
        val ids = Regex("\"(pack_[a-z_]+)\"").findAll(server.substringAfter("PRODUCT_IDS").substringBefore("];"))
            .map { it.groupValues[1] }.toList()
        assertEquals(PackCatalog.packs.map { it.productId }, ids)
    }

    @Test fun accountIdMatchesTheServerHash() {
        // Same value the server computes in functions/logic.js for uid "someUid".
        assertEquals(
            "f77a98130484efa687927b87e21aa5c42bd682ffe78e3f872b98d7a278c57390",
            AccessViewModel.obfuscatedAccountId("someUid")
        )
    }

    @Test fun firstTestOfEveryFolderIsFreeAndTheRestAreLocked() {
        for (pack in PackCatalog.packs) for (folder in pack.folders) {
            folder.forEachIndexed { i, exam ->
                assertEquals("${exam.id} free?", i == 0, PackCatalog.isFree(exam.id))
                assertEquals("${exam.id} locked?", i != 0, PackCatalog.isLocked(exam.id, emptySet()))
            }
        }
    }

    @Test fun ownedPackUnlocksOnlyItsOwnTests() {
        val rrb = PackCatalog.packs.first { it.productId == "pack_rrb" }
        val pgi = PackCatalog.packs.first { it.productId == "pack_pgi" }
        val lockedRrb = rrb.folders.flatten().drop(1).first()
        val lockedPgi = pgi.folders.flatten().first { PackCatalog.isLocked(it.id, emptySet()) }
        assertFalse(PackCatalog.isLocked(lockedRrb.id, setOf("pack_rrb")))
        assertTrue(PackCatalog.isLocked(lockedPgi.id, setOf("pack_rrb")))
    }

    @Test fun noTestBelongsToTwoPacks() {
        val ids = PackCatalog.packs.flatMap { p -> p.folders.flatten().map { it.id } }
        assertEquals("a test id appears in more than one pack or folder", ids.size, ids.toSet().size)
    }

    @Test fun nclexAndUnlistedTestsStayFree() {
        QuestionRepository.nclexCategories.forEach {
            assertNull(PackCatalog.packFor(it.id))
            assertFalse(PackCatalog.isLocked(it.id, emptySet()))
        }
        assertFalse(PackCatalog.isLocked("some-unknown-id", emptySet()))
    }
}
