# ADR 0013: Replaceable payment gateway via dependency injection

- **Status:** Accepted
- **Date:** 2026-12-08
- **Complements:** [ADR 0008](0008-payments-with-stripe.md)

## Context

Stripe is the first gateway, but it must be possible to **replace it or add others** (Mercado Pago, Pix, Adyen...) **without changing the domain or the use cases**. Gateways differ in:
- how the frontend collects the data (Payment Element, Pix QR code, redirect);
- how they report the result (webhook format and signature);
- whether they support **authorization + capture** (card) or only direct charge (Pix).

## Decision

### 1. Backend: `PaymentGateway` output port

The domain and the use cases know **only** this interface, with the system's own types and no Stripe types:

```java
public interface PaymentGateway {

    /** Creates the charge at the provider. Returns the external reference and the data the frontend needs. */
    PaymentSession start(PaymentRequest request);

    /** Fetches the current state at the provider (source of truth, BR10). */
    PaymentStatus fetchStatus(String externalReference);

    /** Captures an authorized amount. */
    void capture(String externalReference, String idempotencyKey);

    /** Cancels the charge/authorization, if not yet captured. */
    void cancel(String externalReference);

    /** Refunds an amount already charged (needed for providers without deferred capture). */
    void refund(String externalReference, String idempotencyKey);

    /** true = authorize now and capture later (card); false = charge directly (Pix). */
    boolean supportsDeferredCapture();

    /** Provider identifier: "stripe", "fake", "mercadopago"... */
    String provider();
}

record PaymentRequest(UUID reservationId, Money amount, String idempotencyKey) {}
record PaymentSession(String externalReference, String provider, Map<String, String> clientData) {}
```

- `clientData` carries what the frontend needs, specific to each provider (e.g. Stripe's `clientSecret`, the Pix QR code), **without the backend interpreting it**.
- `PaymentStatus` is the domain's own enum (`CREATED`, `AUTHORIZED`, `CAPTURED`, `DECLINED`, `CANCELLED`); each adapter translates the provider's states.

### 2. Backend: generic notifications (webhooks)

- Each provider has its own **input adapter**: `POST /webhooks/{provider}`, which validates the signature **the way that provider does it** and translates the payload.
- All of them call the **same use case**: `HandlePaymentNotificationUseCase`, with a neutral object:

```java
record PaymentNotification(String provider, String eventId, String externalReference, PaymentStatus status) {}
```

### 3. Backend: selection by configuration (dependency injection)

- Each adapter is a Spring bean conditional on a property:
  ```java
  @Component
  @ConditionalOnProperty(name = "payment.gateway", havingValue = "stripe")
  class StripePaymentGateway implements PaymentGateway { ... }

  @Component
  @ConditionalOnProperty(name = "payment.gateway", havingValue = "fake", matchIfMissing = true)
  class FakePaymentGateway implements PaymentGateway { ... }
  ```
- Use cases receive `PaymentGateway` through the constructor; Spring injects the active adapter.
- Switching gateways = creating a new adapter + changing `payment.gateway`. **Domain and use cases do not change.**

### 4. Business rules that depend on capability

The use case checks `supportsDeferredCapture()`:
- **true** (Stripe/card): authorize → capture if the reservation is `PENDING`, otherwise cancel (ADR 0008).
- **false** (e.g. Pix): the charge is already settled; if it arrives for an `EXPIRED`/`CANCELLED` reservation → `refund`.

### 5. Frontend: payment component per provider

- The backend returns `{ provider, clientData }` when the payment starts.
- Angular defines a `PaymentProviderComponent` interface and registers the implementations via an **`InjectionToken`** (e.g. `StripePaymentComponent`, `FakePaymentComponent`), picking the right one by `provider`.
- The other components (reservation screen, countdown) know nothing about Stripe.

### 6. Automated guarantees (ArchUnit)

- Only the `payment.adapter.out.gateway.stripe` package and the Stripe webhook may depend on `com.stripe..`.
- `domain` and `application` do not depend on any payment SDK.

## Alternatives considered

- **Use the Stripe SDK directly in the use cases**: faster, but locks the system into Stripe.
- **Minimal interface (only `charge`)**: cannot handle authorization/capture or asynchronous notifications.

## Consequences

- ✅ New gateway = new adapter (backend) + new component (frontend) + configuration.
- ✅ `FakePaymentGateway` makes it possible to run and test everything without a provider account.
- ✅ Clearly demonstrates the value of hexagonal architecture and dependency injection.
- ⚠️ The interface must be generic enough without becoming the "lowest common denominator"; `clientData` and `supportsDeferredCapture()` are the flexibility points.
