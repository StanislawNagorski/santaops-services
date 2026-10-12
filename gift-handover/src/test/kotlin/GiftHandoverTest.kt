package org.santaops.handover

import java.time.LocalDate.parse as d
import kotlin.test.*

class GiftHandoverTest {
    private val scores = LinkedHashMap<String, ChildScore>()
    private val letters = mutableSetOf<String>()
    private val wishes = mutableListOf<Wish>()
    private var stock = Stock(5, 0, 0)
    private var ships = listOf<Shipment>()

    private fun sut() = GiftHandover(
        object : RegistryV3 { override fun canonicalChildren() = scores.keys.toList() },
        object : NiceScoreApi { override fun classify(canonicalId: String) = scores.getValue(canonicalId) },
        object : WishIntakeApi {
            override fun hasEffectiveLetter(canonicalId: String) = canonicalId in letters
            override fun effectiveWishes(canonicalId: String) = wishes.filter { it.childId == canonicalId }
        },
        object : InventoryStore { override fun latestStock(giftId: String) = stock; override fun shipments(giftId: String) = ships })

    private fun child(id: String, nice: Boolean, score: Double, letter: Boolean = true, prio: Int = 1, rec: String = "2026-11-10") {
        scores[id] = ChildScore(nice, score); if (letter) letters += id; wishes += Wish(id, "G-T1", prio, 1, d(rec))
    }

    @Test fun niceChildWithoutLetterAndLetterWithoutNiceBothDropOut() {
        child("CH-9001", true, 6.0); child("CH-9002", true, 6.0, letter = false); child("CH-9003", false, 1.0)
        assertEquals(listOf("CH-9001"), sut().eligibleChildren())
    }

    @Test fun stockRulesAreAppliedInOrder() {
        stock = Stock(onHand = 10, reserved = 2, quarantined = 1)
        ships = listOf(Shipment("G-T1", 2, d("2026-12-09"), "in_transit"), Shipment("G-T1", 4, d("2026-12-18"), "in_transit"),
            Shipment("G-T1", 3, d("2026-12-02"), "received"), Shipment("G-T1", 9, d("2026-12-10"), "cancelled"))
        assertEquals(9, sut().allocatable("G-T1"))
    }

    @Test fun cutoffDayIsIncluded() {
        ships = listOf(Shipment("G-T1", 1, d("2026-12-12"), "in_transit")); assertEquals(6, sut().allocatable("G-T1"))
    }

    @Test fun shortageFollowsTheAllocationOrder() {
        stock = Stock(2, 0, 0)
        child("CH-9001", true, 6.0, prio = 2); child("CH-9002", true, 9.0, prio = 1); child("CH-9003", true, 7.0, prio = 1)
        child("CH-9004", true, 7.0, prio = 1, rec = "2026-11-02")
        val a = sut().allocate("G-T1")
        assertEquals(listOf("CH-9002", "CH-9004"), a.served.map { it.childId })
        assertEquals(2, a.shortage)
    }

    @Test fun overSubscribedStockNeverGoesNegative() {
        stock = Stock(1, 3, 0); child("CH-9001", true, 6.0)
        assertEquals(0, sut().allocate("G-T1").served.size)
    }
}
