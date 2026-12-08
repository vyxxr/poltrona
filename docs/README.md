# Documentation

Structure inspired by [arc42](https://arc42.org) and the [C4 model](https://c4model.com).

| # | Document | Contents |
|---|---|---|
| 01 | [Overview](01-overview.md) | Problem, goals, MVP scope and what is left out |
| 02 | [Functional requirements](02-functional-requirements.md) | FRs with acceptance criteria |
| 03 | [Non-functional requirements](03-non-functional-requirements.md) | Concurrency, performance, security, observability... |
| 04 | [Domain](04-domain.md) | Ubiquitous language, entities, rules and states |
| 05 | [Architecture](05-architecture.md) | C4 diagrams, hexagonal architecture, communication between components |
| 06 | [Flows](06-flows.md) | Sequence diagrams: reserve, pay, expire |
| 07 | [Infrastructure](07-infrastructure.md) | Docker, minikube, MiniStack, Terraform |
| 08 | [Observability](08-observability.md) | Logs, metrics and alarms (CloudWatch) |
| 09 | [Roadmap](09-roadmap.md) | Development phases |
| — | [ADRs](adr/) | Architecture decision records |

## Conventions

- Requirements have stable IDs: `FR01`, `NFR01`... Tests, PRs and commits can reference them.
- Diagrams are written in **Mermaid**, directly in the Markdown, and GitHub renders them.
- Every relevant architecture decision becomes an **ADR** in `adr/`, using the [template](adr/0000-template.md).
- **Code and documentation are in English** ([ADR 0009](adr/0009-code-in-english.md), [ADR 0018](adr/0018-documentation-in-english.md)). The product UI is in Brazilian Portuguese; the glossary in [04](04-domain.md) lists the UI labels. Only the root README is translated, into Portuguese and Spanish ([ADR 0019](adr/0019-translated-readme.md)).
- Items marked **❓ Open** still need a decision.
- **Product name: Poltrona.** It is used as the brand and as the technical prefix: Java package `com.poltrona`, images `poltrona/core-api`, `poltrona/bff` and `poltrona/web`, AWS resources `poltrona-*` and metrics namespace `Poltrona`. Component names (`core-api`, `bff`, frontend) do not change.
