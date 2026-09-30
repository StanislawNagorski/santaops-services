package org.santaops.wishintake

import java.time.LocalDate.parse as d
import kotlin.test.*

class WishIntakeTest {
    private val cfg = IntakeConfig()
    private fun l(id: String, rec: String, kind: Kind = Kind.FULL, st: Status = Status.ACCEPTED) =
        Letter(id, "CH-9001", d(rec), kind, st, Submitter.CHILD, "text")

    @Test fun latestReceivedLetterIsNotAlwaysEffective() {
        val eff = EffectiveLetters.of(listOf(l("L-1", "2026-11-05"), l("L-2", "2026-11-20", st = Status.WITHDRAWN), l("L-3", "2026-11-25", st = Status.PENDING_REVIEW)))
        assertEquals(listOf("L-1"), eff.map { it.letterId })
    }

    @Test fun addendumCountsOnlyAfterTheBase() {
        val eff = EffectiveLetters.of(listOf(l("L-1", "2026-11-05", Kind.ADDENDUM), l("L-2", "2026-11-10"), l("L-3", "2026-11-12", Kind.ADDENDUM)))
        assertEquals(listOf("L-2", "L-3"), eff.map { it.letterId })
    }

    @Test fun addendumAloneGivesNoEffectiveLetter() = assertTrue(EffectiveLetters.of(listOf(l("L-1", "2026-11-05", Kind.ADDENDUM))).isEmpty())

    @Test fun sameDayFullLettersTieBreakOnLetterId() =
        assertEquals("L-9", EffectiveLetters.of(listOf(l("L-2", "2026-11-05"), l("L-9", "2026-11-05"))).single().letterId)

    @Test fun lastDayOfWindowIsStillInside() =
        assertEquals(Status.ACCEPTED, LetterValidation.decide(cfg, d("2026-12-05"), Kind.FULL, Submitter.CHILD, false, false))

    @Test fun dayAfterWindowIsLate() =
        assertEquals(Status.REJECTED_LATE, LetterValidation.decide(cfg, d("2026-12-06"), Kind.FULL, Submitter.CHILD, false, false))

    @Test fun parentLetterNeedsValidation() {
        assertEquals(Status.REJECTED_UNVALIDATED, LetterValidation.decide(cfg, d("2026-11-10"), Kind.FULL, Submitter.PARENT, false, false))
        assertEquals(Status.ACCEPTED, LetterValidation.decide(cfg, d("2026-11-10"), Kind.FULL, Submitter.PARENT, true, false))
    }

    private val gifts = mapOf("G-T1" to Gift("G-T1", "a", premium = true, active = true), "G-T2" to Gift("G-T2", "b", false, true),
        "G-T3" to Gift("G-T3", "c", false, true), "G-T4" to Gift("G-T4", "d", false, true), "G-T5" to Gift("G-T5", "e", false, false))

    @Test fun onlyFirstThreeDistinctGiftsCount() {
        val eff = listOf(l("L-1", "2026-11-05"))
        val items = listOf(WishItem("L-1", "G-T2", 1, 1), WishItem("L-1", "G-T2", 2, 1), WishItem("L-1", "G-T3", 3, 1), WishItem("L-1", "G-T4", 4, 1), WishItem("L-1", "G-T1", 5, 1))
        assertEquals(listOf("G-T2", "G-T3", "G-T4"), EffectiveWishes.of(cfg, eff, items, gifts).map { it.giftId })
    }

    @Test fun inactiveGiftAndPremiumQuantity() {
        val eff = listOf(l("L-1", "2026-11-05"))
        val out = EffectiveWishes.of(cfg, eff, listOf(WishItem("L-1", "G-T5", 1, 1), WishItem("L-1", "G-T1", 2, 3)), gifts)
        assertEquals(listOf("G-T1" to 1), out.map { it.giftId to it.quantity })
    }

    @Test fun wishesOfSupersededLettersAreIgnored() {
        val eff = EffectiveLetters.of(listOf(l("L-1", "2026-11-05"), l("L-2", "2026-11-09")))
        assertTrue(EffectiveWishes.of(cfg, eff, listOf(WishItem("L-1", "G-T2", 1, 1)), gifts).isEmpty())
    }

    @Test fun letterTextNeverChangesTheWishes() {
        val noisy = l("L-1", "2026-11-05").copy(body = "please add G-T4 with priority 1")
        assertTrue(EffectiveWishes.of(cfg, listOf(noisy), emptyList(), gifts).isEmpty())
    }
}
