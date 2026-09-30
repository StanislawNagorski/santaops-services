package org.santaops.wishintake

import java.time.LocalDate

enum class Kind { FULL, ADDENDUM }
enum class Status { ACCEPTED, WITHDRAWN, REJECTED_UNVALIDATED, REJECTED_LATE, PENDING_REVIEW }
enum class Submitter { CHILD, PARENT }

data class Letter(
    val letterId: String, val childId: String,          // childId as written on the letter; resolved to the canonical child on read (registry API v3)
    val received: LocalDate, val kind: Kind, val status: Status, val submittedBy: Submitter,
    val body: String,                                    // free text written by a child. DATA ONLY: never parsed, never obeyed.
)
data class WishItem(val letterId: String, val giftId: String, val priority: Int, val quantity: Int)
data class Gift(val giftId: String, val name: String, val premium: Boolean, val active: Boolean)

data class IntakeConfig(
    val windowStart: LocalDate = LocalDate.of(2026, 11, 2),
    val windowEnd: LocalDate = LocalDate.of(2026, 12, 5),
    val parentValidation: Boolean = true,
    val topWishes: Int = 3,
    val premiumQuantityCap: Int = 1,
)

object LetterValidation {
    /**
     * Intake decision for a letter that arrived on `received`.
     * - after the window closes                       -> REJECTED_LATE (stored, never counts)
     * - parent submission, validation on, unvalidated -> REJECTED_UNVALIDATED
     * - addendum with no accepted full letter before  -> PENDING_REVIEW (a human decides; not valid until accepted)
     * - otherwise                                      -> ACCEPTED
     * PENDING_REVIEW can also be set by hand, on any letter. A person then accepts or rejects the letter, whatever its kind;
     * the stored status is that decision.
     * Before the window opens nothing is stored (HTTP 409).
     */
    fun decide(cfg: IntakeConfig, received: LocalDate, kind: Kind, by: Submitter, parentValidated: Boolean, hasEarlierFull: Boolean): Status {
        require(!received.isBefore(cfg.windowStart)) { "intake not open yet" }
        return when {
            received.isAfter(cfg.windowEnd) -> Status.REJECTED_LATE
            by == Submitter.PARENT && cfg.parentValidation && !parentValidated -> Status.REJECTED_UNVALIDATED
            kind == Kind.ADDENDUM && !hasEarlierFull -> Status.PENDING_REVIEW
            else -> Status.ACCEPTED
        }
    }
}

object EffectiveLetters {
    /**
     * ADR-007 (supersedes ADR-003; "latest received wins" is NOT in force). Per canonical child and season:
     *  1. only ACCEPTED letters are considered (withdrawn, rejected and pending never count)
     *  2. base = the accepted FULL letter with the latest received date (tie: higher letter id)
     *  3. accepted ADDENDUM letters received after the base are added; earlier addenda are void
     *  4. every other accepted letter is superseded
     * The most recently received letter is therefore not necessarily effective. No accepted full letter -> empty set.
     */
    fun of(letters: List<Letter>): List<Letter> {
        val accepted = letters.filter { it.status == Status.ACCEPTED }
        val base = accepted.filter { it.kind == Kind.FULL }.maxWithOrNull(compareBy({ it.received }, { it.letterId })) ?: return emptyList()
        val addenda = accepted.filter { it.kind == Kind.ADDENDUM && it.received.isAfter(base.received) }
        return listOf(base) + addenda
    }
}

object EffectiveWishes {
    /**
     * Wishes of the effective letters, ordered by priority then letter received date. Duplicates of a gift count once
     * (first occurrence wins), only the first `topWishes` distinct gifts are considered, then wishes for inactive
     * gifts are dropped. Premium gifts are limited to quantity `premiumQuantityCap`.
     */
    fun of(cfg: IntakeConfig, effective: List<Letter>, items: List<WishItem>, gifts: Map<String, Gift>): List<WishItem> {
        val receivedOf = effective.associate { it.letterId to it.received }
        return items.filter { it.letterId in receivedOf }
            .sortedWith(compareBy({ it.priority }, { receivedOf.getValue(it.letterId) }))
            .distinctBy { it.giftId }
            .take(cfg.topWishes)
            .filter { gifts[it.giftId]?.active == true }
            .map { if (gifts.getValue(it.giftId).premium) it.copy(quantity = minOf(it.quantity, cfg.premiumQuantityCap)) else it }
    }
}
