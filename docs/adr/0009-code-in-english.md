# ADR 0009: Code in English, documentation in Portuguese

- **Status:** Accepted. The documentation language part is superseded by [ADR 0018](0018-documentation-in-english.md)
- **Date:** 2026-12-08

## Context

The documentation is in Portuguese, but the code needs a single, consistent language. Mixing languages (`ReservaService.findByStatus`) hurts readability and code search.

## Decision

- **All code is in English**: classes, methods, variables, enums, events, tables, columns, API routes, queue/topic/bucket names, metrics, alarms, commit messages and comments.
- ~~**The documentation stays in Portuguese**, and the domain glossary is the official Portuguese ↔ English dictionary.~~ Superseded by [ADR 0018](0018-documentation-in-english.md): the documentation is in English too.
- Text shown to end users (frontend, API error messages) is in Brazilian Portuguese.

## Alternatives considered

- **Code in Portuguese**: closer to the documentation, but outside industry practice, and it inevitably mixes with the frameworks' English (`getReserva`, `@Transactional`).

## Consequences

- ✅ Industry standard; accessible to reviewers from any country.
- ✅ Consistent with frameworks and libraries.
- ⚠️ The [domain glossary](../04-domain.md#ubiquitous-language) must stay up to date, since it maps domain terms to the pt-BR labels shown in the UI.
