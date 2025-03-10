package org.santaops.nicescore

import java.time.Clock
import java.time.LocalDate

/** Public API. The method name is historical and stays for existing callers. */
interface GrzecznyApi { fun isGrzeczny(childID: String): Boolean }

class NiceScoreService(private val events: EventStore, private val clock: Clock) : GrzecznyApi {
    override fun isGrzeczny(childID: String): Boolean =
        ScoringV1.classify(childID, events, LocalDate.now(clock)).nice
}
