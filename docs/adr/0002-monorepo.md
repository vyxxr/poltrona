# ADR 0002: Monorepo

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The project has a frontend, a BFF, a domain service, infrastructure and documentation. It is maintained by one person and serves as a portfolio.

## Decision

A single repository:

```
frontend/     # Angular
bff/          # Spring Boot
services/     # domain services (initially core-api)
infra/        # Docker, Kubernetes, Terraform
docs/         # documentation and ADRs
```

## Alternatives considered

- **One repository per component**: closer to large companies, but multiplies CI configuration and makes cross-component changes harder. For a reviewer, it also makes it harder to see the whole system.

## Consequences

- ✅ Full view of the system in one place, which is ideal for a portfolio.
- ✅ Changes across frontend, BFF and service in a single commit/PR.
- ⚠️ CI needs path filters so it does not run everything on every change.
