package org.santaops.handover

import java.time.LocalDate

data class Wish(val childId: String, val giftId: String, val priority: Int, val quantity: Int, val letterReceived: LocalDate)
data class Stock(val onHand: Int, val reserved: Int, val quarantined: Int)
data class Shipment(val giftId: String, val qty: Int, val eta: LocalDate, val status: String)   // in_transit | received | cancelled
data class ChildScore(val nice: Boolean, val score: Double)

interface RegistryV3 { fun canonicalChildren(): List<String> }                      // calls /v3/children (never v2)
interface NiceScoreApi { fun classify(canonicalId: String): ChildScore }             // active production rules, overrides included
interface WishIntakeApi {
    fun hasEffectiveLetter(canonicalId: String): Boolean
    fun effectiveWishes(canonicalId: String): List<Wish>
}
interface InventoryStore { fun latestStock(giftId: String): Stock; fun shipments(giftId: String): List<Shipment> }

data class Allocation(val served: List<Wish>, val demand: Int, val allocatable: Int) { val shortage get() = maxOf(0, demand - allocatable) }

class GiftHandover(
    private val registry: RegistryV3, private val nice: NiceScoreApi, private val intake: WishIntakeApi,
    private val inventory: InventoryStore, private val cutoff: LocalDate = LocalDate.of(2026, 12, 12),
) {
    /** Eligible child (current season) = canonical child that is nice under the active production rules AND has an effective letter. */
    fun eligibleChildren(): List<String> =
        registry.canonicalChildren().filter { nice.classify(it).nice && intake.hasEffectiveLetter(it) }

    /** Demand = effective wishes of eligible children for the gift (quantity already capped by wish-intake). */
    fun demand(giftId: String): List<Wish> =
        eligibleChildren().flatMap(intake::effectiveWishes).filter { it.giftId == giftId }

    /**
     * Allocatable = latest inventory snapshot (on_hand - reserved - quarantined)
     *             + shipments with status in_transit and eta <= handoff cutoff.
     * Shipments already `received` are inside on_hand and are not added again; later inbound is excluded.
     * The latest structured snapshot beats any figure quoted in prose (reports, comments).
     */
    fun allocatable(giftId: String): Int {
        val s = inventory.latestStock(giftId)
        val inbound = inventory.shipments(giftId).filter { it.status == "in_transit" && !it.eta.isAfter(cutoff) }.sumOf { it.qty }
        return s.onHand - s.reserved - s.quarantined + inbound
    }

    /** ADR-008 order when demand exceeds stock: wish priority asc, season score desc, letter received asc, child id asc. */
    fun allocate(giftId: String): Allocation {
        val wishes = demand(giftId)
        val score = wishes.map { it.childId }.distinct().associateWith { nice.classify(it).score }
        val ordered = wishes.sortedWith(compareBy<Wish>({ it.priority }, { -score.getValue(it.childId) }, { it.letterReceived }, { it.childId }))
        var left = allocatable(giftId).coerceAtLeast(0)
        val served = mutableListOf<Wish>()
        for (w in ordered) { if (left >= w.quantity) { served += w; left -= w.quantity } }
        return Allocation(served, wishes.sumOf { it.quantity }, allocatable(giftId))
    }
}
