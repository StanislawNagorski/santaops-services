package org.santaops.nicescore

import java.time.LocalDate

data class BehaviourEvent(
    val eventId: String, val childId: String, val eventDate: LocalDate, val season: Int,
    val category: String, val points: Int, val source: String, val validity: String,
)
data class Classification(val childId: String, val nice: Boolean, val score: Int)
interface EventStore { fun eventsFor(ids: Set<String>, season: Int): List<BehaviourEvent> }
