package org.santaops.nicescore

import kotlin.test.*

class AliasResolutionTest {
    private val w = FakeWorld(
        listOf(ev("CH-9001", "kindness", 4), ev("NP-90001", "kindness", 4), ev("NP-90001", "chores", 3)),
        known = setOf("CH-9001"), aliases = mapOf("NP-90001" to "CH-9001"))

    @Test fun aliasAndCanonicalGiveTheSameAnswer() {
        val byAlias = w.service().classify("NP-90001"); val byCanonical = w.service().classify("CH-9001")
        assertEquals(byCanonical.nice, byAlias.nice); assertEquals(byCanonical.score, byAlias.score)
        assertEquals("CH-9001", byAlias.childId)
    }

    @Test fun eachRowIsCountedOnce() = assertEquals(11.0, w.service().classify("CH-9001").score)  // 4 + 4 (cap 10 not reached per category) + 3
}
