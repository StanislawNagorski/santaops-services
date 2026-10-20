package org.santaops.registry

import java.io.File
import kotlin.test.*

/** REG-85: the published contract describes what `ChildRegistry.view` returns. */
class ContractV3Test {
    private val contract = File("../contracts/child-registry-v3.openapi.yaml").readText()

    @Test fun childResponseNamesTheFieldsOfChildView() {
        assertContains(contract, "  /v3/children/{childId}:")
        assertContains(contract, "canonicalId: {type: string}")
        assertContains(contract, "resolvedFrom: {type: string, nullable: true}")
        assertContains(contract, "effectiveAliases: {type: array, items: {type: string}")
    }

    @Test fun canonicalIdAndAliasesAreAlwaysPresent() = assertContains(contract, "required: [canonicalId, effectiveAliases]")

    @Test fun errorsAreNamed() {
        assertContains(contract, "'400': {description: Malformed ID}")
        assertContains(contract, "'404': {description: Well-formed ID that is neither")
    }
}
