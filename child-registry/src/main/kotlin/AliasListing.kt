package org.santaops.registry

/** 3.5.0-rc1: one page of the effective aliases of a canonical child, sorted. Proposed rows are not aliases and are never returned. */
fun ChildRegistry.listAliases(id: String, page: Int = 0, pageSize: Int = 50): List<String> {
    require(page >= 0 && pageSize in 1..100) { "page >= 0, pageSize 1..100" }
    return effectiveAliasesOf(resolve(id).canonicalId).sorted().drop(page * pageSize).take(pageSize)
}
