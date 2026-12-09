# 01. Overview

## Problem

When selling **cinema** tickets, every seat is assigned and many people pick seats for the same showtime at the same time, especially at premieres and preview screenings. The system must:

- guarantee that **a seat is never sold to two people for the same showtime**;
- give the buyer **time to complete the payment** without losing the seat;
- **release seats** from abandoned reservations so others can buy them;
- show the **room as a drawing**, so the buyer can choose where to sit.

The cinema domain was chosen in [ADR 0015](adr/0015-cinema-domain.md).

## Project goal

Build a cinema ticket reservation and sales system that solves these problems and, at the same time, serves as a **portfolio project**, demonstrating:

| Skill | Where it shows up |
|---|---|
| Java + hexagonal architecture | `core-api`: domain isolated from frameworks |
| BFF | Aggregating API tailored to the Angular app |
| Angular | Now-playing movies, **seat map**, reservation countdown, user area |
| Docker | Image for each component and `docker-compose` for development |
| Kubernetes | Deployment on minikube with probes, ConfigMaps, Secrets and HPA |
| Terraform | Provisioning of the "AWS" resources (MiniStack) and the cluster |
| CloudWatch | Structured logs, business metrics and alarms |
| Payment gateway integration | Stripe: Payment Intents, manual capture, webhooks, idempotency |
| External data API integration | TMDB: movies now playing in Brazil ([ADR 0016](adr/0016-movie-catalog-via-tmdb.md)) |

## MVP scope

1. Purchase **without login** (guest), providing only the email at payment; registration completed later
2. Now-playing movies (from **TMDB**) and showtimes by cinema and date
3. **Seat map** with the status of each seat for the showtime ([ADR 0017](adr/0017-grid-based-seat-map.md))
4. Reservation of up to 8 seats, held for **10 minutes**, with a choice of **full price or half price** per seat
5. Automatic expiration of unpaid reservations
6. Card payment via **Stripe (test mode)**, with a fake gateway as an alternative
7. PDF ticket generation, with download
8. Tickets sent by **email** (MailDev in the local environment)
9. "Minhas reservas e ingressos" (My reservations and tickets) area for users with a completed registration

## Out of MVP scope

- Admin panel to register cinemas, rooms and showtimes (cinemas and rooms come from a *seed*; showtimes, from the schedule generator)
- Legal half-price ticket (*meia-entrada*) quota per showtime (40%) and validation of the half-price document
- Rooms with curved rows and couple seats (*namoradeira*)
- Concession stand/combos, loyalty programs and coupons
- Cancellation of paid purchases and refunds
- Stripe **live mode** payments (test mode only)
- Other payment methods (Pix, boleto)
- Sending email to real inboxes (locally, everything goes to MailDev)
- Virtual queue or waiting room for highly contested showtimes
- Multiple languages

## Actors

| Actor | Description |
|---|---|
| **Visitor** | Browses movies, showtimes and seat maps without any token |
| **Guest** | Visitor who started a purchase; identified by a guest token; provides the email when paying |
| **User** | Person with a completed registration (verified email and password); sees the purchase history |
| **Buyer** | Generic term for a guest or user who makes a reservation |
| **System** | Automatic processes: movie synchronization, reservation expiration, ticket generation, notifications |
| **Stripe** | External system: processes the card payment and reports the result via webhook |
| **TMDB** | External system: provides the movies now playing in Brazil |
