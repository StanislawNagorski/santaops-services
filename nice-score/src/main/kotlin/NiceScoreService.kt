package org.santaops.nicescore

import java.time.Clock
import java.time.LocalDate

/** Legacy public API. The method name is historical ("Naughty-o-Meter") and stays for existing callers. */
interface GrzecznyApi {
    /**
     * true = nice, false = not nice under the ACTIVE engine (config `nice_score.engine`). Never null.
     *
     * Failures are never mapped to false. They are thrown and mapped to HTTP codes in contracts/nice-score.openapi.yaml:
     *  - malformed id (not CH-dddd and not NP-ddddd)  -> InvalidChildIdException, 400. Both engines.
     *  - well-formed id the registry does not know    -> v2: UnknownChildException, 404.
     *                                                    v1: no registry lookup exists; the id has no rows, score 0, result true.
     *  - alias id (NP-ddddd)                          -> v2: resolved to the canonical child (effective aliases only).
     *                                                    v1: treated as a separate child with only its own rows.
     *  - event store or registry unreachable          -> ScoreUnavailableException, 503.
     */
    fun isGrzeczny(childID: String): Boolean
}

class NiceScoreService(
    private val cfg: NiceScoreConfig,
    private val events: EventStore,
    private val registry: RegistryPort,
    private val overrides: OverrideStore,
    private val chairs: ChairRegister,
    private val clock: Clock,
) : GrzecznyApi {

    override fun isGrzeczny(childID: String): Boolean = classify(childID).nice

    fun classify(childID: String): Classification {
        if (!Regex("^(CH-\\d{4}|NP-\\d{5})$").matches(childID)) throw InvalidChildIdException(childID)
        val today: LocalDate = LocalDate.now(clock)
        return try {
            when (cfg.engine) {
                Engine.V1 -> ScoringV1.classify(childID, events, today)
                Engine.V2 -> ScoringV2.classify(childID, cfg, events, registry, overrides, chairs, today)
            }
        } catch (e: java.io.IOException) { throw ScoreUnavailableException(e)
        } catch (e: RegistryUnavailableException) { throw ScoreUnavailableException(e) }
    }
}
