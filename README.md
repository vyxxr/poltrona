# Poltrona

**English** · [Português](README.pt-BR.md) · [Español](README.es.md)

> Pick your seat at the movies.

**Poltrona** (Portuguese for "armchair", the name for a cinema seat in Brazil) is a **movie ticketing** system with **temporary seat holds**: the user picks a movie that is now playing and a showtime, selects seats on the **seat map** of the room, the seats are held for 10 minutes, and the purchase is confirmed with a **Stripe** payment (test mode), producing a PDF ticket.

A personal study and portfolio project, focused on:

- **Java 21 + Spring Boot** with **hexagonal architecture**
- **Angular** frontend and a **BFF** (Backend for Frontend)
- **Docker**, **Kubernetes** (minikube) and **Terraform**
- AWS services emulated locally with **MiniStack** (SQS, SNS, S3, **CloudWatch**)
- Now-playing movies from the **TMDB** API
- **Stripe** payments (Payment Intents, manual capture, webhooks)
- **Guest checkout** (no sign-up) with tickets sent by email (MailDev)

> No real AWS resources are used: everything runs locally. Stripe is used in test mode only and is optional: without keys, the system uses a fake payment gateway. Likewise, without a TMDB key, a fixed list of movies is used.

> This product uses the TMDB API but is not endorsed or certified by TMDB.

## Documentation

All documentation lives in [`docs/`](docs/README.md): requirements, domain, architecture, decisions (ADRs) and roadmap. Code and documentation are in English ([ADR 0018](docs/adr/0018-documentation-in-english.md)); the product UI is in Brazilian Portuguese.

## Status

✅ Phase 0 complete: documentation and project definition.

✅ Phase 1 complete: domain and use cases.

🚧 In progress: Phase 2, persistence and API ([roadmap](docs/09-roadmap.md)).
