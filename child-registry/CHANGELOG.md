# child-registry changelog (legacy name: Elf Census)

## 3.5.0-rc1 (2026-11-26, dev only)
- REG-93: `GET /v3/children/{id}/aliases` lists effective aliases page by page (proposed aliases are never listed). The `effectiveAliases` field of 3.4.0 stays.

## 3.4.0 (2026-10-20)
- REG-88: `GET /v3/children/{id}` returns `effectiveAliases`, so nice-score can count each event once per canonical child.

## 3.3.0 (2026-07-28)
- REG-71 / ADR-006: API v3, effective aliases resolve to the canonical child (`resolvedFrom` shows the requested alias). v2 stays read-only and does not resolve.
