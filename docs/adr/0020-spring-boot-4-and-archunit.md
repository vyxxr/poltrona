# ADR 0020: Spring Boot 4.2 and ArchUnit for the backend

- **Status:** Accepted
- **Date:** 2026-12-08
- **Complements:** [ADR 0001](0001-hexagonal-architecture.md), [ADR 0010](0010-modular-monolith-backend.md)

## Context

The `core-api` and the BFF are Spring Boot applications, but no version was pinned. ADR 0010 also left open whether module boundaries are checked with ArchUnit or Spring Modulith.

## Decision

1. The `core-api` and the BFF use **Spring Boot 4.2.0**, the latest release, on Java 21.
2. Architecture rules (hexagonal layers and module boundaries) are checked with **ArchUnit** tests, as listed in [05-architecture.md](../05-architecture.md#dependency-rules-checked-by-archunit). Spring Modulith is not used.

## Alternatives considered

- **Spring Boot 3.5**: more tutorials and answers online, but the project starts from scratch and would have to migrate later.
- **Spring Modulith**: verifies module boundaries out of the box and adds an event publication registry, but hides the mechanism. Writing the rules by hand in ArchUnit has more learning value (same reasoning as [ADR 0012](0012-transactional-outbox.md)), and ArchUnit is still needed for the hexagonal layer rules.

## Consequences

- ✅ Starts on the current Spring generation, no upcoming major migration.
- ✅ Every architecture rule is an explicit, readable test.
- ⚠️ Fewer learning resources for Spring Boot 4 than for 3.x; check the official docs when examples differ.
- ⚠️ ArchUnit rules for module boundaries must be written and maintained by hand.
