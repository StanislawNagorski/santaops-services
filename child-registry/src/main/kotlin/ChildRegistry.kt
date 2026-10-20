package org.santaops.registry

/** Canonical IDs are CH-dddd. Legacy alias IDs are NP-ddddd (the old Elf Census numbering). */
object ChildIds {
    private val canonical = Regex("^CH-\\d{4}$")
    private val alias = Regex("^NP-\\d{5}$")
    fun isWellFormed(id: String?) = id != null && (canonical.matches(id) || alias.matches(id))
}

enum class AliasStatus { EFFECTIVE, PROPOSED }

data class AliasRow(val aliasId: String, val canonicalId: String, val status: AliasStatus)

sealed interface Resolution {
    val canonicalId: String
    data class Canonical(override val canonicalId: String) : Resolution
    data class ViaAlias(val aliasId: String, override val canonicalId: String) : Resolution
}

data class ChildView(val canonicalId: String, val resolvedFrom: String?, val effectiveAliases: List<String>)

class InvalidChildIdException(id: String?) : IllegalArgumentException("malformed child id: $id")   // HTTP 400
class UnknownChildException(id: String) : NoSuchElementException("unknown child id: $id")         // HTTP 404
class RegistryUnavailableException(cause: Throwable) : RuntimeException(cause)                    // HTTP 503

interface ChildStore { fun exists(canonicalId: String): Boolean; fun allCanonicalIds(): List<String> }
interface AliasStore { fun find(id: String): AliasRow?; fun effectiveAliasesOf(canonicalId: String): Set<String> }

class ChildRegistry(private val children: ChildStore, private val aliases: AliasStore) {

    /**
     * Resolution order:
     *  1. malformed id            -> InvalidChildIdException
     *  2. effective alias row     -> ViaAlias (merges are retroactive for all dates, ADR-002, effective 2026-03-01)
     *  3. known canonical child   -> Canonical
     *  4. anything else           -> UnknownChildException
     * A PROPOSED alias row does not merge anything: both IDs stay separate canonical children
     * (a pair under review is not an alias until its status becomes effective).
     * Alias chains are not allowed; an effective alias always points at a canonical ID.
     */
    fun resolve(id: String?): Resolution {
        if (!ChildIds.isWellFormed(id)) throw InvalidChildIdException(id)
        val row = aliases.find(id!!)
        if (row != null && row.status == AliasStatus.EFFECTIVE) {
            check(children.exists(row.canonicalId)) { "alias ${row.aliasId} points at a missing child" }
            return Resolution.ViaAlias(id, row.canonicalId)
        }
        if (children.exists(id)) return Resolution.Canonical(id)
        throw UnknownChildException(id)
    }

    fun effectiveAliasesOf(canonicalId: String): Set<String> = aliases.effectiveAliasesOf(canonicalId)

    /** Body of `GET /v3/children/{childId}`. */
    fun view(id: String?): ChildView {
        val r = resolve(id)
        return ChildView(r.canonicalId, (r as? Resolution.ViaAlias)?.aliasId, effectiveAliasesOf(r.canonicalId).sorted())
    }
}
