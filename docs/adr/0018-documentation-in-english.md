# ADR 0018: Documentation in English

- **Status:** Accepted. Item 4 (single English README) is superseded by [ADR 0019](0019-translated-readme.md)
- **Date:** 2026-12-08
- **Supersedes:** the documentation language part of [ADR 0009](0009-code-in-english.md)

## Context

ADR 0009 put the code in English and kept the documentation in Portuguese, using the domain glossary as a bridge between the two. In practice this meant:

- two vocabularies for the same concepts (`Showtime` in the code, "Sessão" in the docs), plus Portuguese requirement IDs (RF, RNF, RN) next to English code;
- a portfolio project whose README and decisions can't be read by reviewers who don't speak Portuguese;
- a bilingual README that would have to be kept in sync by hand.

## Decision

1. **All documentation is in English**: README, `docs/`, ADRs, diagrams, and comments in configuration files.
2. File names are in English (`04-domain.md`, `0015-cinema-domain.md`).
3. Requirement IDs use English prefixes: **FR** (functional requirement), **NFR** (non-functional requirement) and **BR** (business rule). Numbers are unchanged.
4. ~~There is a single `README.md`, in English. The Portuguese README is removed.~~ Superseded by [ADR 0019](0019-translated-readme.md): the README is translated into Portuguese and Spanish.
5. The **product UI stays in Brazilian Portuguese** (ADR 0009). The domain glossary maps each term to its code name and to its pt-BR UI label. When the docs quote UI text, the Portuguese text is kept with an English gloss, e.g. "Alterar assentos" (Change seats).
6. Brazil-specific concepts keep their Portuguese name on first mention, e.g. half-price ticket (*meia-entrada*).

## Alternatives considered

- **Keep the docs in Portuguese** (ADR 0009): two vocabularies and a smaller audience.
- **Bilingual docs (pt-BR, en, es)**: triple the maintenance while the docs are still changing; translations drift out of date.
- **English docs with Portuguese requirement IDs**: avoids renaming, but mixes languages in the most referenced identifiers.

## Consequences

- ✅ One language for code and docs: the same term everywhere, from the glossary to the class names.
- ✅ Readable by any reviewer.
- ✅ No bilingual files to keep in sync.
- ⚠️ The UI (pt-BR) and the docs (en) use different languages; the glossary is the bridge.
- ⚠️ Portuguese speakers on the project read the docs in a second language.
