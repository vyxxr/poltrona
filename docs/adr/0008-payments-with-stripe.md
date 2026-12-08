# ADR 0008: Payments with Stripe (Payment Intents + manual capture)

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The MVP planned a simulated payment. Integrating a real gateway (in **test mode**) makes the project more realistic and brings interesting problems: card data (PCI), asynchronous confirmation via webhook, idempotency and the **race between payment and reservation expiration**.

Constraints:
- The reservation holds the seats for **10 minutes**.
- The payment may be completed on Stripe and the notification (webhook) may arrive **after** the expiration.
- Anyone who clones the project must be able to run it **without a Stripe account**.

## Decision

1. Use **Stripe in test mode** (`sk_test_` / `pk_test_` keys). The application **refuses to start** with an `sk_live_` key.
2. Integration via **Payment Intents** + **Payment Element** (Stripe.js) embedded in Angular.
   - Card data goes from the browser **directly to Stripe**; it never passes through our backend.
3. **Manual capture** (`capture_method=manual`):
   - The buyer's payment only **authorizes** the amount.
   - **Stripe is the source of truth about the deadline.** When the deadline is reached, the expiration routine checks the PaymentIntent: if it is already authorized (`requires_capture`), it captures and confirms; otherwise, it **cancels** the PaymentIntent, and Stripe then refuses any late attempt.
   - When an authorization is detected (webhook, frontend notice or expiration routine), if the reservation is `PENDING` → **capture** and confirm; if it is expired/cancelled → **cancel** the authorization, with no charge.
4. **Confirmation never trusts the frontend.** The backend always checks Stripe through the API before capturing. There are three redundant triggers: frontend notice after payment, webhook and expiration routine.
5. Webhooks with a **verified signature** (`Stripe-Signature`) and processed **idempotently** (record of the already processed `event.id`).
6. Calls to Stripe use an **Idempotency-Key**.
7. Stripe is an **outbound adapter** of the `PaymentGateway` port, injected by configuration; details in [ADR 0013](0013-replaceable-payment-gateway.md). There is also a **fake** adapter, enabled by profile, used in tests and by anyone without a Stripe account.
8. Locally, webhooks arrive via the **Stripe CLI** running as a container (`stripe/stripe-cli`) in `docker-compose`. Webhooks are recommended but **not required**: the other two triggers guarantee confirmation.

## Planned evolution

Add **Pix** (e.g., Mercado Pago) as a second adapter of the `PaymentGateway` port. Since Pix has no authorization/capture, a late payment will require a refund. This will be recorded in a new ADR.

## Alternatives considered

- **Stripe Checkout (hosted page)**: simpler and with no card UI in our frontend, but the session expires after **at least 30 minutes**, incompatible with the 10-minute deadline. It also takes the user out of the application, so they lose the reservation countdown.
- **Automatic capture + refund**: if the payment is completed after the expiration, a refund would be needed. It works, but creates temporary undue charges and more error cases. Manual capture avoids this.
- **Keep only the simulated payment**: simpler, but demonstrates less.
- **Mercado Pago / Asaas / Pagar.me**: popular in Brazil and support Pix, but with inferior documentation, sandbox and testing tools for learning. Mercado Pago remains a future evolution (Pix).
- **Grace period after the deadline**: rejected. With Stripe as the source of truth, whoever authorized within the deadline is always confirmed, and whoever tried later is refused by Stripe itself.

## Consequences

- ✅ Demonstrates real gateway integration, webhooks, idempotency and handling of the race between payment and expiration.
- ✅ Minimal PCI scope: card data does not pass through the backend.
- ✅ The hexagonal architecture becomes evident: switching Stripe ↔ fake is just switching the adapter.
- ⚠️ The webhook needs a public route to the service (exception to NFR17, see [05](../05-architecture.md)).
- ⚠️ More secrets to manage: `STRIPE_SECRET_KEY` and `STRIPE_WEBHOOK_SECRET`.
- ⚠️ Integration tests depend on `stripe-mock` / signed payloads.
