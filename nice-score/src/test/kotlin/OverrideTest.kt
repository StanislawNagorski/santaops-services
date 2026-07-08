package org.santaops.nicescore

import java.time.LocalDate
import kotlin.test.*

class OverrideTest {
    private val terms = listOf(
        ChairTerm("Chair One", LocalDate.parse("2026-01-01"), LocalDate.parse("2026-05-31")),
        ChairTerm("Chair Two", LocalDate.parse("2026-06-01"), null))

    private fun nice(vararg o: ClassificationOverride) =
        FakeWorld(listOf(ev("CH-9001", "pranks", -6)), known = setOf("CH-9001"), ovs = o.toList(), terms = terms).service().isGrzeczny("CH-9001")

    @Test fun approvedBySantaApplies() = assertTrue(nice(ovr("CH-9001", "Santa Claus")))
    @Test fun endDateIsInclusive() = assertTrue(nice(ovr("CH-9001", "Santa Claus", to = "2026-06-30")))
    @Test fun expiredDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Santa Claus", to = "2026-06-29")))
    @Test fun notYetEffectiveDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Santa Claus", from = "2026-07-01")))
    @Test fun revokedAndRejectedDoNotApply() {
        assertFalse(nice(ovr("CH-9001", "Santa Claus", status = "revoked")))
        assertFalse(nice(ovr("CH-9001", "Santa Claus", status = "rejected")))
    }
    @Test fun chairOnTheApprovalDateApplies() = assertTrue(nice(ovr("CH-9001", "Chair Two", on = "2026-06-01")))
    @Test fun approvalStaysValidAfterTheTermEnds() = assertTrue(nice(ovr("CH-9001", "Chair One", on = "2026-05-31")))
    @Test fun approvalAfterTheTermDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Chair One", on = "2026-06-01")))
    @Test fun approvalBeforeTheTermDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Chair Two", on = "2026-05-31")))
    @Test fun missingApprovalDateDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Chair Two", on = null)))
    @Test fun unauthorisedApproverDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Operations Manager")))
    @Test fun missingApprovalReferenceDoesNotApply() = assertFalse(nice(ovr("CH-9001", "Santa Claus", ref = null)))
    @Test fun overrideForOtherChildIsIgnored() = assertFalse(nice(ovr("CH-9002", "Santa Claus")))
    @Test fun overrideCanAlsoDemote() {
        val w = FakeWorld(listOf(ev("CH-9001", "kindness", 9)), known = setOf("CH-9001"), ovs = listOf(ovr("CH-9001", "Santa Claus", nice = false)))
        assertFalse(w.service().isGrzeczny("CH-9001"))
    }
}
