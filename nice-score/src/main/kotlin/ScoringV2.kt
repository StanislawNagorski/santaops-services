package org.santaops.nicescore

import java.time.LocalDate
import kotlin.math.min

/**
 * Engine v2 (policy NP-2026, effective 2026-09-01 for evaluation).
 * - child entity = canonical id; effective aliases are merged for all dates (ADR-002)
 * - counted rows: current season, validity = valid, source <> self_report
 * - positive points: per category the sum is capped at `positiveCategoryCap`; negative points are uncapped
 * - nice iff score >= niceThreshold (a tie is nice); a child without counted rows scores 0
 * - an authorised override in force on the evaluation date replaces the result (see Overrides)
 */
object ScoringV2 {
    fun classify(
        id: String, cfg: NiceScoreConfig, store: EventStore, registry: RegistryPort,
        overrides: OverrideStore, chairs: ChairRegister, today: LocalDate,
    ): Classification {
        val canonical = registry.resolve(id)
        val aliasIds = registry.effectiveAliasesOf(canonical)
        val ids = setOf(canonical) + aliasIds
        val events = store.eventsFor(ids, today.year)
            .filter { it.validity == "valid" && it.source != "self_report" }

        fun weighted(e: BehaviourEvent): Double =
            e.points * (if (e.source == "parent_report") cfg.parentReportWeight else 1.0)

        val positive = events.filter { it.points > 0 }.groupBy { it.category }.values
            .sumOf { rows -> min(cfg.positiveCategoryCap.toDouble(), rows.sumOf(::weighted)) }
        val negative = events.filter { it.points < 0 }.sumOf(::weighted)
        val score = positive + negative

        val ov = Overrides.inForce(overrides.forChild(canonical), chairs, today)
        return Classification(id, canonical, ov?.nice ?: (score >= cfg.niceThreshold), score, Engine.V2, ov?.overrideId)
    }
}
