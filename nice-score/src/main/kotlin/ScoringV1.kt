package org.santaops.nicescore

import java.time.LocalDate

/**
 * Naughty-o-Meter rules (2025 season): the child is the raw id as stored, the score is the sum of points
 * over all rows of the season (validity and source are ignored), nice iff score >= 0. No alias resolution.
 */
object ScoringV1 {
    fun classify(id: String, events: EventStore, today: LocalDate): Classification {
        val score = events.eventsFor(setOf(id), today.year).sumOf { it.points }
        return Classification(id, score >= 0, score)
    }
}
