# ADR 0014: Guest checkout

- **Status:** Accepted
- **Date:** 2026-12-08
- **Complements:** [ADR 0010](0010-modular-monolith-backend.md)

## Context

Requiring sign-up and login before buying lowers conversion. We want visitors to complete **the whole flow without authenticating**, providing only an **email** to finish the purchase. That email creates a simple account, which the person completes later.

Problems to solve:
1. Without login, who owns the reservation?
2. Without accounts, bots can hold seats in bulk.
3. The typed email is **not verified**: anyone can type someone else's email.
4. How does the guest access the tickets?

## Decision

### 1. Guest token
- When the purchase flow starts without a token, the frontend calls `POST /api/auth/guest`. The `core-api` (`identity` module) creates a `Guest` and issues an **RS256 JWT** with `sub = guestId`, `role = GUEST` and a **2h** lifetime.
- The BFF validates this token like any other and forwards `X-User-Id` (= guestId) and `X-User-Role`.
- The reservation belongs to the token's `buyerId`, whether guest or user.

### 2. Anti-abuse
- **Per-IP rate limit in the BFF**: guest token creation (e.g. 10/h) and reservation creation (e.g. 20/h).
- **BR03**: at most **1 `PENDING` reservation per buyer (guest or user) per showtime**.

### 3. Email required at payment + pending account
- To start the payment, the guest provides an **email**, saved on the reservation (`buyerEmail`) and sent to Stripe as `receipt_email`.
- If the email **does not exist** in the system: a `User` is created with status **`PENDING_VERIFICATION`**, without a password.
- If the email **already exists**: the purchase is associated with that email, but **nobody is logged in** to the existing account.
- The response is **identical** in both cases, so it does not reveal whether the email is registered (*account enumeration*).
- The purchase email includes a **"Complete seu cadastro"** ("Complete your sign-up") link (for `PENDING_VERIFICATION` users) with a **verification token**: random, single-use, stored as a hash, valid for 72h. When using the link, the person sets a password and the user becomes **`ACTIVE`**.
- `ACTIVE` users see under "Minhas reservas" ("My reservations") every purchase made with their verified email.

### 4. Tickets by email
- When all PDFs of a reservation have been generated, the `ticket` module writes the `TicketsIssued` event to the outbox, targeting the `notification` queue.
- The queue consumer sends the email with the **PDFs attached** (read from S3) and, if applicable, the link to complete the sign-up.
- Sent via **SMTP**. In development and on minikube we use **MailDev** (a container with SMTP + a web UI to view sent emails).
- The frontend confirmation screen says: "Enviamos seus ingressos para m***@email.com" ("We sent your tickets to m***@email.com").

## Alternatives considered

- **Require login before reserving**: simpler and safer, but increases drop-off.
- **Account created already active with the typed email**: would let someone "take over" another person's email.
- **Captcha**: more protection against bots, but adds an external dependency; may come later.
- **Mailpit**: equivalent to MailDev; choosing MailDev was a matter of preference.
- **Tickets available only on the confirmation screen**: the guest would lose access after closing the page.

## Consequences

- ✅ Less friction at checkout; sign-up happens naturally afterwards.
- ✅ Real, visible emails in the demo (MailDev).
- ✅ Shows real security concerns: account enumeration, email verification, inventory abuse.
- ⚠️ The `identity` module becomes more complex (guests, verification, user states).
- ⚠️ Per-IP rate limiting does not stop distributed attacks; acceptable for the scope.
- ⚠️ If the guest mistypes the email, they do not receive the tickets. Mitigation: confirm the email in the frontend (type it twice or review before paying).
