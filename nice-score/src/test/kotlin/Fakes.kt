package org.santaops.nicescore

import java.time.*

val NOW: Clock = Clock.fixed(Instant.parse("2026-06-30T12:00:00Z"), ZoneId.of("Europe/Berlin"))

fun ev(child: String, cat: String, pts: Int, src: String = "elf_observer", validity: String = "valid", season: Int = 2026) =
    BehaviourEvent("BE-${(child + cat + pts + src).hashCode()}", child, LocalDate.of(season, 6, 1), season, cat, pts, src, validity)

data class ChairTerm(val name: String, val from: LocalDate, val to: LocalDate?)

class FakeWorld(
    val rows: List<BehaviourEvent> = emptyList(),
    val known: Set<String> = emptySet(),
    val aliases: Map<String, String> = emptyMap(),          // effective only: alias -> canonical
    val ovs: List<ClassificationOverride> = emptyList(),
    val terms: List<ChairTerm> = emptyList(),
) {
    val events = object : EventStore {
        override fun eventsFor(ids: Set<String>, season: Int) = rows.filter { it.childId in ids && it.season == season }
    }
    val registry = object : RegistryPort {
        override fun resolve(childId: String) = aliases[childId] ?: if (childId in known) childId else throw UnknownChildException(childId)
        override fun effectiveAliasesOf(canonicalId: String) = aliases.filterValues { it == canonicalId }.keys
    }
    val overrides = object : OverrideStore { override fun forChild(canonicalId: String) = ovs.filter { it.childId == canonicalId } }
    val chairs = object : ChairRegister {
        override fun isChair(name: String, on: LocalDate?) =
            on != null && terms.any { it.name == name && !on.isBefore(it.from) && (it.to == null || !on.isAfter(it.to)) }
    }
    fun service(cfg: NiceScoreConfig = NiceScoreConfig()) = NiceScoreService(cfg, events, registry, overrides, chairs, NOW)
}

fun ovr(child: String, by: String, status: String = "approved", ref: String? = "REF-1", on: String? = "2026-01-01",
        from: String = "2026-01-01", to: String? = null, nice: Boolean = true, id: String = "OV-T") =
    ClassificationOverride(id, child, nice, by, on?.let(LocalDate::parse), ref, status, LocalDate.parse(from), to?.let(LocalDate::parse))
