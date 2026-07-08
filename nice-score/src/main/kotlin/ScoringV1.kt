package org.santaops.nicescore

import java.time.LocalDate

/**
 * Legacy engine (nice-score 1.x, "Naughty-o-Meter"). Kept selectable via `nice_score.engine=v1`.
 * - child entity = the raw id as stored; no alias resolution
 * - score = sum of points over ALL rows of the season; validity and source are ignored
 * - nice iff score >= 0 (a tie is nice)
 * - overrides are ignored
 */
object ScoringV1 {
    fun classify(id: String, events: EventStore, today: LocalDate): Classification {
        val score = events.eventsFor(setOf(id), today.year).sumOf { it.points }
        return Classification(id, id, score >= 0, score.toDouble(), Engine.V1)
    }
}
