package org.santaops.nicescore

import java.time.Clock
import java.time.LocalDate

/** Public API. The method name is historical and stays for existing callers. */
interface GrzecznyApi { fun isGrzeczny(childID: String): Boolean }

class InvalidChildIdException(id: String?) : IllegalArgumentException("malformed child id: $id")

class NiceScoreService(private val events: EventStore, private val clock: Clock) : GrzecznyApi {
    override fun isGrzeczny(childID: String): Boolean {
        if (!Regex("^(CH-\\d{4}|NP-\\d{5})$").matches(childID)) throw InvalidChildIdException(childID)
        return ScoringV1.classify(childID, events, LocalDate.now(clock)).nice
    }
}
