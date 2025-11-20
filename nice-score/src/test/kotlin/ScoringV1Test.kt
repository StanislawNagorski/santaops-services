package org.santaops.nicescore

import java.time.*
import kotlin.test.*

class ScoringV1Test {
    private fun ev(child: String, pts: Int, src: String = "elf_observer") =
        BehaviourEvent("BE-1", child, LocalDate.of(2025, 5, 1), 2025, "x", pts, src, "valid")
    private fun svc(vararg rows: BehaviourEvent) = NiceScoreService(
        object : EventStore { override fun eventsFor(ids: Set<String>, season: Int) = rows.filter { it.childId in ids && it.season == season } },
        Clock.fixed(Instant.parse("2025-12-15T12:00:00Z"), ZoneId.of("Europe/Berlin")))

    @Test fun tieIsNice() = assertTrue(svc(ev("CH-9001", 3), ev("CH-9001", -3)).isGrzeczny("CH-9001"))
    @Test fun selfReportCounts() = assertTrue(svc(ev("CH-9001", 9, "self_report"), ev("CH-9001", -4)).isGrzeczny("CH-9001"))
    @Test fun malformedIdIsRejected() { assertFailsWith<InvalidChildIdException> { svc().isGrzeczny("9001") } }
    @Test fun aliasIsAnotherChild() = assertFalse(svc(ev("CH-9001", -5), ev("NP-90001", 9)).isGrzeczny("CH-9001"))
}
