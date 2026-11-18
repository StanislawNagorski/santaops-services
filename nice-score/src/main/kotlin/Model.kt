package org.santaops.nicescore

import java.time.LocalDate

enum class Engine { V1, V2 }

/** Defaults here are the code defaults; production values come from GitOps config (`nice_score.*`). */
data class NiceScoreConfig(
    val engine: Engine = Engine.V2,
    val niceThreshold: Int = 5,
    val parentReportWeight: Double = 1.0,   // absent in prod config = 1.0
    val positiveCategoryCap: Int = 10,
)

data class BehaviourEvent(
    val eventId: String, val childId: String, val eventDate: LocalDate, val season: Int,
    val category: String, val points: Int,
    val source: String,      // elf_observer | school_note | parent_report | self_report
    val validity: String,    // valid | duplicate | retracted | recovered_corrupt
)

data class ClassificationOverride(
    val overrideId: String, val childId: String, val nice: Boolean,
    val approvedBy: String, val approvedOn: LocalDate?, val approvalRef: String?,
    val status: String,      // approved | rejected | revoked
    val effectiveFrom: LocalDate, val effectiveTo: LocalDate?,
)

data class Classification(
    val requestedId: String, val childId: String, val nice: Boolean, val score: Double,
    val engine: Engine, val overrideId: String? = null,
)

class InvalidChildIdException(id: String?) : IllegalArgumentException("malformed child id: $id")   // 400
class UnknownChildException(id: String) : NoSuchElementException("unknown child id: $id")         // 404
class RegistryUnavailableException(cause: Throwable) : RuntimeException(cause)                     // thrown by the registry adapter
class ScoreUnavailableException(cause: Throwable) : RuntimeException(cause)                        // 503

interface EventStore {
    /** Rows whose child_id is exactly one of `ids`, for the season. No alias expansion, no filtering on validity. */
    fun eventsFor(ids: Set<String>, season: Int): List<BehaviourEvent>
}
interface RegistryPort {   // backed by child-registry API v3 (3.4.0 or later)
    fun resolve(childId: String): String                       // canonical id; throws UnknownChildException
    fun effectiveAliasesOf(canonicalId: String): Set<String>   // field `effectiveAliases` of GET /v3/children/{childId}
}
interface OverrideStore { fun forChild(canonicalId: String): List<ClassificationOverride> }
interface ChairRegister {   // backed by the NLRB chair register (table nlrb_chair_term): data with validity dates, inclusive
    fun isChair(name: String, on: LocalDate?): Boolean
}
