# 08. Observability

## Logs

- Structured **JSON** format (Logback + JSON encoder).
- Required fields: `timestamp`, `level`, `service`, `correlationId`, `userId` (when present), `message`.
- The **correlation ID** is generated in the BFF (or received from the `X-Correlation-Id` header), propagated to the service via header and to SQS/SNS messages via *message attributes*.
- Sent to **CloudWatch Logs** (one log group per service).

## Metrics (CloudWatch Metrics)

Namespace: `Poltrona`

### Business

| Metric | Type | Description |
|---|---|---|
| `ReservationsCreated` | counter | Reservations created |
| `ReservationsConfirmed` | counter | Paid reservations |
| `ReservationsExpired` | counter | Reservations that expired without payment |
| `ReservationsCancelled` | counter | Reservations cancelled by the buyer |
| `SeatConflicts` | counter | Attempts to reserve an unavailable seat |
| `HalfPriceTickets` | counter | Half-price tickets sold (share of half price per showtime) |
| `MoviesSynchronized` | counter | Movies updated in the TMDB sync |
| `PaymentsAuthorized` | counter | Authorizations received via webhook |
| `PaymentsCaptured` | counter | Payments actually charged |
| `PaymentsDeclined` | counter | Declined cards |
| `AuthorizationsCancelledOnExpiration` | counter | Authorizations released because the reservation expired (payment × expiration race) |
| `TimeToPayment` | distribution | Seconds between reserving and paying |
| `GuestCheckouts` | counter | Purchases completed by guests |
| `RegistrationsCompleted` | counter | Users who completed registration through the link |
| `EmailsSent` / `EmailsFailed` | counter | Emails sent / failed |

Conversion rate = `ReservationsConfirmed / ReservationsCreated`.

### Technical

| Metric | Description |
|---|---|
| HTTP latency p95/p99 per endpoint | Via Micrometer |
| 5xx error rate | BFF and service |
| `ApproximateNumberOfMessagesVisible` | Queue depth |
| Messages in the DLQ | Processing failures |
| Ticket generation time | From confirmation to the PDF in S3 |
| Stripe API latency and errors | Per operation (create, capture, cancel) |
| TMDB sync failures | Job errors and timeouts; the catalog becomes stale, but sales go on |
| Webhooks received / rejected | Per event type; rejected = invalid signature |
| Old pending authorizations | `AUTHORIZED` payments older than X minutes without capture/cancellation |

## Alarms (CloudWatch Alarms)

| Alarm | Condition | Why |
|---|---|---|
| `dlq-not-empty` | Any DLQ > 0 messages | Something is failing repeatedly |
| `expiration-queue-backlog` | Visible messages in `reservation-expiration` > 100 for 5 min | Consumer stopped: seats stuck |
| `http-5xx-rate` | 5xx rate > 5% in 5 min | Instability |
| `low-conversion` | Conversion < 10% in 1h | Possible payment problem (business alarm) |
| `stripe-errors` | Stripe API errors > 5 in 5 min | Gateway unavailable or invalid key |
| `webhooks-rejected` | Webhooks with invalid signature > 0 | Wrong secret or fraud attempt |
| `stuck-authorizations` | Old pending authorizations > 0 | Lost webhook: money authorized with no decision |
| `email-failures` | `EmailsFailed` > 0 in 15 min | Buyer without tickets |
| `rate-limit-spike` | 429 responses > 100 in 5 min | Possible bot attack on the inventory |

## Dashboard

A CloudWatch dashboard (via Terraform) with: reservations by status, conversion, p95 latency, queue depth and DLQs.

> ❓ If MiniStack does not support dashboards and alarms, alternative: Grafana reading from the emulated CloudWatch, or Prometheus + Grafana in the cluster.
