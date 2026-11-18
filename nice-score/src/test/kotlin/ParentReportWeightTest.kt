package org.santaops.nicescore

import kotlin.test.*

class ParentReportWeightTest {
    private val w = FakeWorld(listOf(ev("CH-9001", "kindness", 6, "parent_report"), ev("CH-9001", "chores", 1)), known = setOf("CH-9001"))

    @Test fun defaultWeightIsOne() = assertTrue(w.service().isGrzeczny("CH-9001"))
    @Test fun halfWeightChangesTheOutcome() = assertFalse(w.service(NiceScoreConfig(parentReportWeight = 0.5)).isGrzeczny("CH-9001"))
}
