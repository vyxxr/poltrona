# ADR 0019: README translated into Portuguese and Spanish

- **Status:** Accepted
- **Date:** 2026-12-08
- **Supersedes:** item 4 of [ADR 0018](0018-documentation-in-english.md) (single English README)

## Context

ADR 0018 moved all documentation to English and removed the Portuguese README, to avoid keeping translations in sync while the docs were still changing.

The README is the project's front page. The product targets the Brazilian market, and many portfolio readers (recruiters, Latin American developers) prefer Portuguese or Spanish. Unlike the rest of `docs/`, the README is short and changes little.

## Decision

1. `README.md` stays in English and is the **source of truth**.
2. It has two translations: `README.pt-BR.md` (Brazilian Portuguese) and `README.es.md` (Spanish).
3. All three start with a language switcher: `English · Português · Español`.
4. Any change to `README.md` updates both translations in the same commit.
5. Everything else (`docs/`, ADRs, code, comments) stays in English only, as decided in ADR 0018.

## Alternatives considered

- **English-only README** (ADR 0018): simpler, but less welcoming to the readers the project is built for.
- **Translate all of `docs/`**: about 1,400 lines plus the ADRs, three times over; this is the drift ADR 0018 rightly avoided.

## Consequences

- ✅ The front page is readable in the three languages most relevant to the project.
- ✅ Translation cost is limited to one short file.
- ⚠️ The translations must be kept in sync by hand; a stale translation is a bug.
- ⚠️ Links from the translations lead to English-only docs.
