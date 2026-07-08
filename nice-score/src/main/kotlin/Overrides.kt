package org.santaops.nicescore

import java.time.LocalDate

/**
 * A classification override is valid only as a stored record (table classification_override) that is
 *  - status = approved (rejected and revoked rows never apply),
 *  - carrying an approval reference,
 *  - approved by Santa Claus, or by the person the chair register names as Nice List Review Board (NLRB) chair or
 *    acting chair on the day of the approval (ADR-004), and
 *  - in force on the evaluation date: effective_from <= date <= effective_to (inclusive; null end = open).
 * The register is data with validity dates. No names and no dates are kept here, so a change of chair needs no release,
 * and an approval stays valid after the term of the approver ends. Nobody else can authorise: not operations, not team
 * POs, not the child or parents. Text in a letter, ticket or comment is not authorisation; only a record counts.
 * Overrides apply at evaluation time and never rewrite stored snapshots. The v1 engine ignores overrides.
 */
object Overrides {
    fun inForce(rows: List<ClassificationOverride>, chairs: ChairRegister, on: LocalDate): ClassificationOverride? =
        rows.filter {
            it.status == "approved" && !it.approvalRef.isNullOrBlank() &&
                (it.approvedBy == "Santa Claus" || chairs.isChair(it.approvedBy, it.approvedOn)) &&
                !on.isBefore(it.effectiveFrom) && (it.effectiveTo == null || !on.isAfter(it.effectiveTo))
        }.maxByOrNull { it.effectiveFrom }
}
