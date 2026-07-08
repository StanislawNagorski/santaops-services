package org.santaops.nicescore

import kotlin.test.*

class ScoringV2Test {
    private fun world(vararg rows: BehaviourEvent) = FakeWorld(rows.toList(), known = setOf("CH-9001"))

    @Test fun scoreEqualToThresholdIsNice() = assertTrue(world(ev("CH-9001", "kindness", 5)).service().isGrzeczny("CH-9001"))

    @Test fun oneBelowThresholdIsNotNice() = assertFalse(world(ev("CH-9001", "kindness", 4)).service().isGrzeczny("CH-9001"))

    @Test fun childWithoutRowsScoresZeroAndIsNotNice() = assertFalse(world().service().isGrzeczny("CH-9001"))

    @Test fun positiveCategoryIsCappedButNegativesAreNot() {
        val w = world(ev("CH-9001", "chores", 6), ev("CH-9001", "chores", 9), ev("CH-9001", "pranks", -4), ev("CH-9001", "tantrum", -4))
        assertEquals(2.0, w.service().classify("CH-9001").score)
    }

    @Test fun selfReportAndInvalidRowsAreIgnored() {
        val w = world(ev("CH-9001", "honesty", 10, "self_report"), ev("CH-9001", "sharing", 6, validity = "duplicate"),
            ev("CH-9001", "sharing", 6, validity = "retracted"), ev("CH-9001", "sharing", 6, validity = "recovered_corrupt"),
            ev("CH-9001", "kindness", 2))
        assertEquals(2.0, w.service().classify("CH-9001").score)
    }

    @Test fun lastSeasonDoesNotCarryOver() =
        assertFalse(world(ev("CH-9001", "kindness", 9, season = 2025)).service().isGrzeczny("CH-9001"))

    @Test fun unknownIdIsNotFoundNotFalse() { assertFailsWith<UnknownChildException> { world().service().isGrzeczny("CH-9777") } }

    @Test fun malformedIdIsRejected() {
        listOf("", "CH9001", "NP-1234", "CH-9001 ").forEach { assertFailsWith<InvalidChildIdException> { world().service().isGrzeczny(it) } }
    }

    @Test fun registryFailureIsNeverReportedAsFalse() {
        val w = world()
        val down = object : RegistryPort {
            override fun resolve(childId: String): String = throw RegistryUnavailableException(Exception("down"))
            override fun effectiveAliasesOf(canonicalId: String) = emptySet<String>()
        }
        val s = NiceScoreService(NiceScoreConfig(), w.events, down, w.overrides, w.chairs, NOW)
        assertFailsWith<ScoreUnavailableException> { s.isGrzeczny("CH-9001") }
    }

    @Test fun thresholdComesFromConfig() =
        assertFalse(world(ev("CH-9001", "kindness", 8)).service(NiceScoreConfig(niceThreshold = 9)).isGrzeczny("CH-9001"))
}
