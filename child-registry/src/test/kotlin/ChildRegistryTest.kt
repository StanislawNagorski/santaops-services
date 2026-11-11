package org.santaops.registry

import kotlin.test.*

class ChildRegistryTest {
    private val children = object : ChildStore {
        val ids = setOf("CH-9001", "CH-9002", "CH-9003", "CH-9004")
        override fun exists(canonicalId: String) = canonicalId in ids
        override fun allCanonicalIds() = ids.toList()
    }
    private val rows = listOf(
        AliasRow("NP-90001", "CH-9001", AliasStatus.EFFECTIVE),
        AliasRow("CH-9004", "CH-9003", AliasStatus.PROPOSED),
    )
    private val aliases = object : AliasStore {
        override fun find(id: String) = rows.firstOrNull { it.aliasId == id }
        override fun effectiveAliasesOf(canonicalId: String) =
            rows.filter { it.canonicalId == canonicalId && it.status == AliasStatus.EFFECTIVE }.map { it.aliasId }.toSet()
    }
    private val registry = ChildRegistry(children, aliases)

    @Test fun canonicalResolvesToItself() = assertEquals("CH-9002", registry.resolve("CH-9002").canonicalId)

    @Test fun effectiveAliasResolvesToCanonical() {
        val r = registry.resolve("NP-90001")
        assertIs<Resolution.ViaAlias>(r)
        assertEquals("CH-9001", r.canonicalId)
    }

    @Test fun viewReturnsTheRequestedAliasAndAllEffectiveAliases() =
        assertEquals(ChildView("CH-9001", "NP-90001", listOf("NP-90001")), registry.view("NP-90001"))

    @Test fun viewNeverReturnsProposedAliases() = assertEquals(emptyList(), registry.view("CH-9003").effectiveAliases)

    @Test fun proposedAliasDoesNotMerge() = assertEquals("CH-9004", registry.resolve("CH-9004").canonicalId)

    @Test fun splitTwinsKeepSeparateIds() {   // REG-104
        assertEquals(listOf("CH-9001", "CH-9002"), listOf("CH-9001", "CH-9002").map { registry.resolve(it).canonicalId })
        assertFalse("CH-9002" in registry.effectiveAliasesOf("CH-9001"))
    }

    @Test fun wellFormedButUnknownIsNotFound() { assertFailsWith<UnknownChildException> { registry.resolve("CH-9999") } }

    @Test fun malformedIsRejected() {
        listOf("", "ch-9001", "CH-90011", "NP-9001", " CH-9001", null).forEach {
            assertFailsWith<InvalidChildIdException> { registry.resolve(it) }
        }
    }
}
