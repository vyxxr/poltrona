# ADR 0001: Hexagonal architecture in the domain service

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The core of the system has important business rules (seat concurrency, deadlines, reservation states) and several external integrations: Postgres, SQS, SNS, S3, payment and PDF generation. We want to test the rules without depending on infrastructure and be able to replace integrations without touching the domain.

## Decision

The `core-api` follows the **hexagonal architecture (Ports & Adapters)**:
- `domain`: plain Java, no frameworks.
- `application`: use cases and ports (inbound and outbound interfaces).
- `adapter`: port implementations (REST, JPA, SQS, S3...).

The dependency rules are checked automatically with **ArchUnit**.

## Alternatives considered

- **Traditional layered architecture (controller/service/repository)**: simpler, but the domain ends up coupled to JPA and Spring.
- **Full Clean Architecture**: conceptually similar, but with more layers and ceremony than the project needs.

## Consequences

- ✅ Domain testable with fast unit tests.
- ✅ Replaceable integrations (e.g., in-memory adapter in tests, MiniStack in dev).
- ✅ Showcases the skill in the portfolio.
- ⚠️ More classes and mappings (domain entity ↔ JPA entity ↔ DTO).
