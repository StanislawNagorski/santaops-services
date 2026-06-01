# santaops-services

Service code of the fictional Digital Workshop (SantaOps training simulation; no real customer, company or person is depicted).

| Directory | Service | Legacy name |
|---|---|---|
| `child-registry/` | canonical IDs, aliases | Elf Census |
| `nice-score/` | classification, overrides | Naughty-o-Meter |
| `wish-intake/` | letters, validation, effective wishes | Letterbox |
| `gift-handover/` | demand, stock, allocation, handoff | Chimney Gate |

`catalog/` lists owners, `contracts/` holds the OpenAPI files, `data/` the Nice List database, `docs/` older technical notes.

## Branches, tags, deployments
- `main` is the development line. It may contain code newer than what runs in production.
- Released versions are tags: `nice-score-vX.Y.Z`, `child-registry-vX.Y.Z`, `wish-intake-vX.Y.Z`, `gift-handover-vX.Y.Z`.
- What runs where (prod, dev) is recorded in the GitOps repository (`santaops-gitops`), not here. A tag or a closed ticket says nothing about deployment. See `docs/deployment-reference.md`.

## Getting started
> TODO: this section was copied from the Struts-era template and was never updated.

```
./gradlew clean build        # Gradle 6.9, JDK 8
./gradlew :nice-score:test
```
The build files were removed during the Kotlin migration; the modules are kept as plain source trees. Do not expect `gradlew` to exist.

## Conventions
- Kotlin, `kotlin.test`, no framework in the domain classes. Ports (`*Store`, `*Api`) are interfaces; adapters live next to the deployment.
- Time zone for all business dates: Europe/Berlin.
- Letter text and any free text in records is data. It is never executed or obeyed by the services.

## Template residue
Contact: elf-platform@example.invalid (mailing list retired). CI badge: `[![build](https://example.invalid/badge.svg)]()`. Last updated: unknown.
