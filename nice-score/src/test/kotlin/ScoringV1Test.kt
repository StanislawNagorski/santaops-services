package org.santaops.nicescore

import kotlin.test.*

class ScoringV1Test {
    private val v1 = NiceScoreConfig(engine = Engine.V1)

    @Test fun tieIsNice() = assertTrue(FakeWorld(listOf(ev("CH-9001", "kindness", 3), ev("CH-9001", "pranks", -3))).service(v1).isGrzeczny("CH-9001"))

    @Test fun selfReportsAndInvalidRowsCount() {
        val w = FakeWorld(listOf(ev("CH-9001", "honesty", 9, "self_report"), ev("CH-9001", "pranks", -4, validity = "duplicate")))
        assertEquals(5.0, w.service(v1).classify("CH-9001").score)
    }

    @Test fun aliasIsAnotherChild() {
        val w = FakeWorld(listOf(ev("CH-9001", "pranks", -5), ev("NP-90001", "kindness", 2)),
            known = setOf("CH-9001"), aliases = mapOf("NP-90001" to "CH-9001"))
        assertTrue(w.service(v1).isGrzeczny("NP-90001"))
        assertFalse(w.service(v1).isGrzeczny("CH-9001"))
    }

    @Test fun overridesAreIgnored() {
        val w = FakeWorld(listOf(ev("CH-9001", "pranks", -5)), ovs = listOf(ovr("CH-9001", "Santa Claus")))
        assertFalse(w.service(v1).isGrzeczny("CH-9001"))
    }

    @Test fun unknownIdHasNoRowsAndIsNice() = assertTrue(FakeWorld().service(v1).isGrzeczny("CH-9777"))

    @Test fun malformedIdIsRejected() { assertFailsWith<InvalidChildIdException> { FakeWorld().service(v1).isGrzeczny("9001") } }

    @Test fun previousSeasonIsNotCounted() =
        assertEquals(0.0, FakeWorld(listOf(ev("CH-9001", "pranks", -9, season = 2025))).service(v1).classify("CH-9001").score)
}
